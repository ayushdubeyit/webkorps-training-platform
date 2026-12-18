package com.webkorps.platform.uspulse.dto;

import java.math.BigDecimal;

public record UsPulseCityResponse(Long id, String cityKey, String displayName,
                                 BigDecimal latitude, BigDecimal longitude,
                                 String timeZone, String currentTime,
                                 String indiaTime) {}
