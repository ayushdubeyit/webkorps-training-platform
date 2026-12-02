package com.webkorps.platform.dto;

import java.time.LocalDateTime;

public record ProjectToolResourceResponse(
        Long id,
        String toolId,
        String type,
        String title,
        String description,
        String fileName,
        String mimeType,
        String version,
        long fileSizeBytes,
        LocalDateTime uploadedAt,
        String fileReference
) { }
