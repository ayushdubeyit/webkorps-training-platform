package com.webkorps.platform.tracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import com.webkorps.platform.tracker.entity.WorkStatus;

public record DailyLogResponse(Long id, LocalDate logDate, int dayNumber, String topicsCovered,
                               String learningSummary, BigDecimal hoursWorked, WorkStatus workStatus,
                               String blockers, LocalDateTime submittedAt,
                               LocalDateTime updatedAt, boolean editable, List<TrackerRemarkResponse> remarks) { }
