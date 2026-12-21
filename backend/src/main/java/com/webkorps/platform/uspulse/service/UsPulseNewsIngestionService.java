package com.webkorps.platform.uspulse.service;

import com.webkorps.platform.uspulse.entity.UsPulseFeedItem;
import com.webkorps.platform.uspulse.repository.UsPulseFeedItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@ConditionalOnProperty(prefix = "app.us-pulse", name = "ingestion-enabled", havingValue = "true", matchIfMissing = true)
public class UsPulseNewsIngestionService {
    private static final Logger LOGGER = LoggerFactory.getLogger(UsPulseNewsIngestionService.class);
    private static final List<String> RELEVANT_TERMS = List.of("technology", "software", "cloud", "artificial intelligence", " ai ",
            "cybersecurity", "semiconductor", "data center", "layoff", "restructur", "earnings", "acquisition", "merger",
            "microsoft", "amazon", "aws", "google cloud", "nvidia", "meta platforms", "apple", "salesforce", "oracle", "ibm", "openai");
    private static final List<String> EXCLUDED_TERMS = List.of("celebrity", "sports", "football", "election", "campaign", "political debate");
    private final UsPulseFeedItemRepository feedRepository;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8))
            .followRedirects(HttpClient.Redirect.NORMAL).build();
    @Value("${app.us-pulse.news-feeds:https://blogs.microsoft.com/feed/,https://cloud.google.com/blog/rss/,https://aws.amazon.com/about-aws/whats-new/recent/feed/,https://techcrunch.com/feed/}")
    private String feedUrls;

    public UsPulseNewsIngestionService(UsPulseFeedItemRepository feedRepository) { this.feedRepository = feedRepository; }

    @Scheduled(fixedDelayString = "${app.us-pulse.news-refresh-ms:21600000}", initialDelayString = "${app.us-pulse.ingestion-initial-delay-ms:60000}")
    public void refreshNews() {
        for (String url : feedUrls.split(",")) {
            if (url.isBlank()) continue;
            try { ingest(url.trim()); }
            catch (Exception exception) { LOGGER.warn("US Pulse news feed unavailable: {}", url, exception); }
        }
    }

    public void ingest(String feedUrl) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(feedUrl)).timeout(Duration.ofSeconds(20))
                .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml")
                .header("User-Agent", "WebkorpsTrainingPlatform/1.0 (employee-awareness)").GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300)
            throw new IllegalStateException("RSS source returned HTTP " + response.statusCode());
        if (response.body().length() > 5_000_000) throw new IllegalStateException("RSS source response exceeded the size limit");
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        Document document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(response.body())));
        NodeList entries = document.getElementsByTagName("item");
        if (entries.getLength() == 0) entries = document.getElementsByTagName("entry");
        String sourceName = sourceName(feedUrl);
        for (int index = 0; index < Math.min(entries.getLength(), 100); index++) {
            Element entry = (Element) entries.item(index);
            String title = text(entry, "title");
            String link = link(entry);
            String summary = clean(text(entry, "description", "summary", "content"));
            if (title.isBlank() || !validHttpUrl(link) || !isRelevant(title + " " + summary)) continue;
            String category = category(title + " " + summary);
            String key = "news:" + digest(link);
            UsPulseFeedItem item = feedRepository.findByExternalKey(key).orElseGet(UsPulseFeedItem::new);
            item.setCategory(category);
            item.setHeadline(limit(clean(title), 400));
            item.setSummary(limit(summary.isBlank() ? clean(title) : summary, 12000));
            item.setRelatedCompany(relatedCompany(title + " " + summary));
            item.setSourceName(sourceName);
            item.setSourceUrl(limit(link, 1500));
            item.setExternalKey(key);
            item.setCity(null);
            item.setSeverity(null);
            item.setIssuedAt(null);
            item.setExpiresAt(null);
            item.setPublishedAt(parseDate(text(entry, "pubDate", "published", "updated", "date")));
            item.setRetrievedAt(LocalDateTime.now(ZoneOffset.UTC));
            item.setDetailsJson(null);
            item.setActive(true);
            feedRepository.save(item);
        }
    }

    private static String text(Element entry, String... names) {
        for (String name : names) {
            NodeList nodes = entry.getElementsByTagName(name);
            if (nodes.getLength() > 0 && nodes.item(0).getTextContent() != null) {
                String result = nodes.item(0).getTextContent().trim();
                if (!result.isBlank()) return result;
            }
        }
        return "";
    }

    private static String link(Element entry) {
        NodeList links = entry.getElementsByTagName("link");
        for (int index = 0; index < links.getLength(); index++) {
            Node node = links.item(index);
            if (node instanceof Element element) {
                String href = element.getAttribute("href");
                if (!href.isBlank()) return href;
            }
            String value = node.getTextContent();
            if (value != null && !value.isBlank()) return value.trim();
        }
        return "";
    }

    private static boolean isRelevant(String value) {
        String normalized = " " + value.toLowerCase(Locale.ROOT) + " ";
        if (EXCLUDED_TERMS.stream().anyMatch(normalized::contains)) return false;
        return RELEVANT_TERMS.stream().anyMatch(normalized::contains);
    }

    private static String category(String value) {
        String normalized = value.toLowerCase(Locale.ROOT);
        if (normalized.contains("earnings") || normalized.contains("acquisition") || normalized.contains("merger")
                || normalized.contains("layoff") || normalized.contains("restructur")) return "CORPORATE";
        return "TECHNOLOGY";
    }

    private static String relatedCompany(String value) {
        String normalized = " " + value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ") + " ";
        for (String company : List.of("Microsoft", "Google", "Amazon", "AWS", "Nvidia", "Meta", "Apple",
                "Salesforce", "Oracle", "IBM", "OpenAI")) {
            String term = " " + company.toLowerCase(Locale.ROOT) + " ";
            if (normalized.contains(term)) return company;
        }
        return null;
    }

    private static String sourceName(String value) {
        String host = URI.create(value).getHost();
        if (host == null) return "RSS source";
        return host.startsWith("www.") ? host.substring(4) : host;
    }

    private static String digest(String value) throws Exception {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }

    private static boolean validHttpUrl(String value) {
        try { String scheme = URI.create(value).getScheme(); return "https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme); }
        catch (Exception ignored) { return false; }
    }

    private static LocalDateTime parseDate(String value) {
        if (value == null || value.isBlank()) return null;
        try { return OffsetDateTime.parse(value).withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime(); } catch (Exception ignored) { }
        try { return ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(); } catch (Exception ignored) { }
        return null;
    }

    private static String clean(String value) { return value == null ? "" : value.replaceAll("(?is)<[^>]+>", " ").replaceAll("\\s+", " ").trim(); }
    private static String limit(String value, int max) { return value.length() <= max ? value : value.substring(0, max); }
}
