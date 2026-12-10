package com.webkorps.platform.tracker.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record EnrollmentRequest(@NotNull LocalDate startDate, @NotNull LocalDate targetEndDate) { }
