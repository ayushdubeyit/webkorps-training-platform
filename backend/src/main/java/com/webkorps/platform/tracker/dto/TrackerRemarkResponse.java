package com.webkorps.platform.tracker.dto;

import java.time.LocalDateTime;

public record TrackerRemarkResponse(Long id, Long managerId, String managerName, String remark,
                                    LocalDateTime createdAt) { }
