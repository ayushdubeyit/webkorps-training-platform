package com.webkorps.platform.controller;

import com.webkorps.platform.tracker.dto.DailyLogResponse;
import com.webkorps.platform.tracker.dto.EnrollmentResponse;
import com.webkorps.platform.tracker.dto.TrackerRemarkRequest;
import com.webkorps.platform.tracker.dto.TrackerRemarkResponse;
import com.webkorps.platform.tracker.entity.EnrollmentStatus;
import com.webkorps.platform.tracker.service.TrainingTrackerService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/manager/training")
public class ManagerTrainingTrackerController {
    private final TrainingTrackerService trackerService;

    public ManagerTrainingTrackerController(TrainingTrackerService trackerService) {
        this.trackerService = trackerService;
    }

    @GetMapping("/enrollments")
    public Page<EnrollmentResponse> enrollments(@RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size,
                                                 @RequestParam(required = false) Long employeeId,
                                                 @RequestParam(required = false) Long moduleId,
                                                 @RequestParam(required = false) EnrollmentStatus status,
                                                 @RequestParam(required = false) LocalDate fromDate,
                                                 @RequestParam(required = false) LocalDate toDate) {
        return trackerService.managerEnrollments(page, size, employeeId, moduleId, status, fromDate, toDate);
    }

    @GetMapping("/enrollments/{enrollmentId}")
    public EnrollmentResponse enrollment(@PathVariable Long enrollmentId) {
        return trackerService.managerEnrollment(enrollmentId);
    }

    @GetMapping("/enrollments/{enrollmentId}/logs")
    public List<DailyLogResponse> logs(@PathVariable Long enrollmentId) {
        return trackerService.managerLogs(enrollmentId);
    }

    @PostMapping("/logs/{logId}/remarks")
    @ResponseStatus(HttpStatus.CREATED)
    public TrackerRemarkResponse addRemark(@PathVariable Long logId, @Valid @RequestBody TrackerRemarkRequest request,
                                           Authentication authentication) {
        return trackerService.addRemark(logId, request, authentication.getName());
    }
}
