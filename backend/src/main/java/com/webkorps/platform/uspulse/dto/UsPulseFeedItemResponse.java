package com.webkorps.platform.uspulse.dto;

import java.time.LocalDateTime;

public record UsPulseFeedItemResponse(Long id, String category, String headline,
                                      String summary, String relatedCompany, String sourceName, String sourceUrl,
                                      String externalKey, Long cityId, String cityName,
                                      String severity, LocalDateTime issuedAt,
                                      LocalDateTime expiresAt, LocalDateTime publishedAt,
                                      LocalDateTime retrievedAt, String detailsJson,
                                      boolean bookmarked, boolean stale) {}
