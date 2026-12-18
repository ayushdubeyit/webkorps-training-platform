package com.webkorps.platform.uspulse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "us_pulse_feed_items")
@Getter
@Setter
@NoArgsConstructor
public class UsPulseFeedItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 32)
    private String category;
    @Column(nullable = false, length = 400)
    private String headline;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String summary;
    @Column(name = "related_company", length = 160)
    private String relatedCompany;
    @Column(name = "source_name", nullable = false, length = 160)
    private String sourceName;
    @Column(name = "source_url", nullable = false, length = 1500)
    private String sourceUrl;
    @Column(name = "external_key", nullable = false, unique = true, length = 600)
    private String externalKey;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "city_id")
    private UsPulseCity city;
    @Column(length = 32)
    private String severity;
    @Column(name = "issued_at")
    private LocalDateTime issuedAt;
    @Column(name = "expires_at")
    private LocalDateTime expiresAt;
    @Column(name = "published_at")
    private LocalDateTime publishedAt;
    @Column(name = "retrieved_at", nullable = false)
    private LocalDateTime retrievedAt;
    @Column(name = "details_json", columnDefinition = "LONGTEXT")
    private String detailsJson;
    @Column(nullable = false)
    private boolean active = true;
}
