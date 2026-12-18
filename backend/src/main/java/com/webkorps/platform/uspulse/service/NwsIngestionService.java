package com.webkorps.platform.uspulse.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.webkorps.platform.uspulse.entity.UsPulseCity;
import com.webkorps.platform.uspulse.entity.UsPulseFeedItem;
import com.webkorps.platform.uspulse.repository.UsPulseCityRepository;
import com.webkorps.platform.uspulse.repository.UsPulseFeedItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@ConditionalOnProperty(prefix = "app.us-pulse", name = "ingestion-enabled", havingValue = "true", matchIfMissing = true)
public class NwsIngestionService {
    private static final Logger LOGGER = LoggerFactory.getLogger(NwsIngestionService.class);
    private static final String API_ROOT = "https://api.weather.gov";
    private final UsPulseCityRepository cityRepository;
    private final UsPulseFeedItemRepository feedRepository;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private long lastRequestAtNanos;
    @Value("${app.us-pulse.contact-email:}")
    private String contactEmail;

    public NwsIngestionService(UsPulseCityRepository cityRepository,
                               UsPulseFeedItemRepository feedRepository,
                               ObjectMapper objectMapper,
                               org.springframework.transaction.PlatformTransactionManager transactionManager) {
        this.cityRepository = cityRepository;
        this.feedRepository = feedRepository;
        this.objectMapper = objectMapper;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Scheduled(fixedDelayString = "${app.us-pulse.weather-refresh-ms:1800000}", initialDelayString = "${app.us-pulse.ingestion-initial-delay-ms:60000}")
    public void refreshWeatherAndAlerts() {
        for (UsPulseCity city : cityRepository.findByActiveTrueOrderByDisplayNameAsc()) {
            try {
                refreshCity(city);
            } catch (Exception exception) {
                LOGGER.warn("US Pulse NWS refresh failed for {}. Existing cached information will remain visible as stale.",
                        city.getCityKey(), exception);
            }
        }
    }

    public void refreshCity(UsPulseCity city) throws Exception {
        String point = city.getLatitude().toPlainString() + "," + city.getLongitude().toPlainString();
        JsonNode pointData = getJson(API_ROOT + "/points/" + point);
        String forecastUrl = pointData.path("properties").path("forecast").asText("");
        if (forecastUrl.isBlank()) throw new IllegalStateException("NWS returned no forecast URL");
        JsonNode forecast = getJson(forecastUrl);
        JsonNode periods = forecast.path("properties").path("periods");
        if (!periods.isArray() || periods.isEmpty()) throw new IllegalStateException("NWS returned no forecast periods");
        JsonNode first = periods.get(0);
        JsonNode weatherDetails = objectMapper.createObjectNode()
                .put("period", first.path("name").asText())
                .put("temperature", first.path("temperature").asInt())
                .put("temperatureUnit", first.path("temperatureUnit").asText("F"))
                .put("conditions", first.path("shortForecast").asText("Forecast unavailable"))
                .put("wind", first.path("windSpeed").asText() + " " + first.path("windDirection").asText())
                .put("forecastUrl", forecastUrl)
                .set("periods", periods.deepCopy());
        JsonNode alertData = getJson(API_ROOT + "/alerts/active?point=" + point);
        JsonNode features = alertData.path("features");
        if (!features.isArray()) throw new IllegalStateException("NWS returned an invalid alerts response");
        List<AlertPayload> alerts = new ArrayList<>();
        for (JsonNode feature : features) {
            JsonNode properties = feature.path("properties");
            if (!"Actual".equalsIgnoreCase(properties.path("status").asText(""))) continue;
            String event = properties.path("event").asText("Weather alert");
            String alertId = feature.path("id").asText(properties.path("id").asText(""));
            if (alertId.isBlank()) continue;
            String summary = firstNonBlank(properties.path("description").asText(""),
                    properties.path("instruction").asText(""), properties.path("headline").asText(event));
            var details = objectMapper.createObjectNode()
                    .put("alertType", properties.path("messageType").asText("Alert"))
                    .put("status", properties.path("status").asText("Actual"))
                    .put("urgency", properties.path("urgency").asText("Unknown"))
                    .put("certainty", properties.path("certainty").asText("Unknown"))
                    .put("area", properties.path("areaDesc").asText(city.getDisplayName()))
                    .put("issuingAuthority", properties.path("senderName").asText("National Weather Service"))
                    .put("instruction", properties.path("instruction").asText(""));
            String sourceUrl = firstNonBlank(properties.path("web").asText(""), feature.path("id").asText(""),
                    "https://www.weather.gov/");
            alerts.add(new AlertPayload(event + " · " + city.getDisplayName(), summary, sourceUrl,
                    "nws-alert:" + city.getCityKey() + ":" + alertId,
                    properties.path("severity").asText("Unknown"), parseDate(properties.path("sent").asText(null)),
                    parseDate(properties.path("expires").asText(null)), parseDate(properties.path("effective").asText(null)),
                    details.toString()));
        }
        transactionTemplate.executeWithoutResult(status -> {
            upsert("WEATHER", "Weather · " + city.getDisplayName(),
                    first.path("name").asText("Forecast") + ": " + first.path("shortForecast").asText("Forecast unavailable"),
                    "National Weather Service", "https://api.weather.gov/points/" + point,
                    "weather:" + city.getCityKey(), city, null, null, null, null, weatherDetails.toString());
            feedRepository.deactivateAlertsForCity(city.getId());
            for (AlertPayload alert : alerts) {
                upsert("EMERGENCIES", alert.headline(), alert.summary(), "National Weather Service",
                        alert.sourceUrl(), alert.externalKey(), city, alert.severity(), alert.issuedAt(),
                        alert.expiresAt(), alert.publishedAt(), alert.details());
            }
        });
    }

    private JsonNode getJson(String url) throws Exception {
        synchronized (this) {
            long remainingNanos = Duration.ofSeconds(1).toNanos() - (System.nanoTime() - lastRequestAtNanos);
            if (lastRequestAtNanos != 0 && remainingNanos > 0) Thread.sleep(Math.max(1, remainingNanos / 1_000_000));
            lastRequestAtNanos = System.nanoTime();
        }
        String userAgent = "WebkorpsTrainingPlatform/1.0" + (contactEmail.isBlank() ? "" : " (" + contactEmail.trim() + ")");
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15))
                .header("Accept", "application/geo+json, application/json")
                .header("User-Agent", userAgent)
                .GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300)
            throw new IllegalStateException("NWS returned HTTP " + response.statusCode());
        return objectMapper.readTree(response.body());
    }

    private void upsert(String category, String headline, String summary, String sourceName, String sourceUrl,
                        String key, UsPulseCity city, String severity, LocalDateTime issuedAt,
                        LocalDateTime expiresAt, LocalDateTime publishedAt, String details) {
        UsPulseFeedItem item = feedRepository.findByExternalKey(key).orElseGet(UsPulseFeedItem::new);
        item.setCategory(category);
        item.setHeadline(limit(headline, 400));
        item.setSummary(limit(firstNonBlank(summary, headline), 12000));
        item.setRelatedCompany(null);
        item.setSourceName(sourceName);
        item.setSourceUrl(limit(sourceUrl, 1500));
        item.setExternalKey(key);
        item.setCity(city);
        item.setSeverity(severity == null ? null : limit(severity, 32));
        item.setIssuedAt(issuedAt);
        item.setExpiresAt(expiresAt);
        item.setPublishedAt(publishedAt);
        item.setRetrievedAt(LocalDateTime.now(ZoneOffset.UTC));
        item.setDetailsJson(details);
        item.setActive(true);
        feedRepository.save(item);
    }

    private static LocalDateTime parseDate(String value) {
        if (value == null || value.isBlank()) return null;
        try { return OffsetDateTime.parse(value).withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime(); }
        catch (Exception ignored) { return null; }
    }

    private record AlertPayload(String headline, String summary, String sourceUrl, String externalKey,
                                String severity, LocalDateTime issuedAt, LocalDateTime expiresAt,
                                LocalDateTime publishedAt, String details) {}

    private static String firstNonBlank(String... values) {
        for (String value : values) if (value != null && !value.isBlank()) return value.trim();
        return "Information unavailable";
    }

    private static String limit(String value, int max) { return value.length() <= max ? value : value.substring(0, max); }
}
