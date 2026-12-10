package com.webkorps.platform.controller;

import com.webkorps.platform.tracker.dto.DailyLogRequest;
import com.webkorps.platform.tracker.dto.DailyLogResponse;
import com.webkorps.platform.tracker.dto.EnrollmentRequest;
import com.webkorps.platform.tracker.dto.EnrollmentResponse;
import com.webkorps.platform.tracker.service.TrainingTrackerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class EmployeeTrainingTrackerController {
    private final TrainingTrackerService trackerService;

    public EmployeeTrainingTrackerController(TrainingTrackerService trackerService) {
        this.trackerService = trackerService;
    }

    @PostMapping("/modules/{moduleId}/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentResponse start(@PathVariable Long moduleId, @Valid @RequestBody EnrollmentRequest request,
                                    Authentication authentication) {
        return trackerService.start(moduleId, request, authentication.getName());
    }

    @GetMapping("/employee/enrollments")
    public List<EnrollmentResponse> myEnrollments(Authentication authentication) {
        return trackerService.myEnrollments(authentication.getName());
    }

    @GetMapping("/employee/enrollments/{enrollmentId}")
    public EnrollmentResponse myEnrollment(@PathVariable Long enrollmentId, Authentication authentication) {
        return trackerService.myEnrollment(enrollmentId, authentication.getName());
    }

    @GetMapping("/employee/enrollments/{enrollmentId}/logs")
    public List<DailyLogResponse> myLogs(@PathVariable Long enrollmentId, Authentication authentication) {
        return trackerService.myLogs(enrollmentId, authentication.getName());
    }

    @PostMapping("/employee/enrollments/{enrollmentId}/logs")
    @ResponseStatus(HttpStatus.CREATED)
    public DailyLogResponse createLog(@PathVariable Long enrollmentId, @Valid @RequestBody DailyLogRequest request,
                                      Authentication authentication) {
        return trackerService.createLog(enrollmentId, request, authentication.getName());
    }

    @PutMapping("/employee/enrollments/{enrollmentId}/logs/{logId}")
    public DailyLogResponse updateLog(@PathVariable Long enrollmentId, @PathVariable Long logId,
                                      @Valid @RequestBody DailyLogRequest request, Authentication authentication) {
        return trackerService.updateLog(enrollmentId, logId, request, authentication.getName());
    }

    @PatchMapping("/employee/enrollments/{enrollmentId}/complete")
    public EnrollmentResponse complete(@PathVariable Long enrollmentId, Authentication authentication) {
        return trackerService.complete(enrollmentId, authentication.getName());
    }
}
