package com.webkorps.platform.tracker.dto;

import com.webkorps.platform.tracker.entity.EnrollmentStatus;
import com.webkorps.platform.tracker.entity.WorkStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record EnrollmentResponse(Long id, Long employeeId, String employeeName, String employeeEmail,
                                 String employeeCode, String department, String jobTitle,
                                 Long moduleId, String moduleName, LocalDate startDate,
                                 LocalDate targetEndDate, EnrollmentStatus status, WorkStatus workStatus,
                                 long dailyUpdateCount, LocalDate lastUpdateDate, boolean missingDailyUpdate, boolean overdue,
                                 LocalDateTime createdAt, LocalDateTime updatedAt) { }
