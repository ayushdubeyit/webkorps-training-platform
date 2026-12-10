package com.webkorps.platform.tracker.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.webkorps.platform.tracker.entity.WorkStatus;

import java.math.BigDecimal;

public record DailyLogRequest(
        @NotBlank @Size(max = 2000) String topicsCovered,
        @NotBlank @Size(max = 5000) String learningSummary,
        @NotNull @DecimalMin("0.0") @DecimalMax("24.0") @Digits(integer = 2, fraction = 2) BigDecimal hoursWorked,
        @NotNull WorkStatus workStatus,
        @Size(max = 3000) String blockers) { }
