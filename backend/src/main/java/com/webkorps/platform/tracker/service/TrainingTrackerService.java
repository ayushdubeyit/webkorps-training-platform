package com.webkorps.platform.tracker.service;

import com.webkorps.platform.common.exception.InvalidAccountStatusException;
import com.webkorps.platform.common.exception.ResourceNotFoundException;
import com.webkorps.platform.identity.entity.EmployeeProfile;
import com.webkorps.platform.identity.entity.User;
import com.webkorps.platform.identity.entity.enums.AccountStatus;
import com.webkorps.platform.identity.entity.enums.UserRole;
import com.webkorps.platform.identity.repository.UserRepository;
import com.webkorps.platform.identity.repository.EmployeeProfileRepository;
import com.webkorps.platform.tracker.dto.*;
import com.webkorps.platform.tracker.entity.*;
import com.webkorps.platform.tracker.repository.*;
import com.webkorps.platform.training.module.entity.TrainingModule;
import com.webkorps.platform.training.module.entity.TrainingModuleStatus;
import com.webkorps.platform.training.module.repository.TrainingModuleRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class TrainingTrackerService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");

    private final ModuleEnrollmentRepository enrollmentRepository;
    private final ModuleDailyLogRepository logRepository;
    private final ModuleTrackerRemarkRepository remarkRepository;
    private final TrainingModuleRepository moduleRepository;
    private final UserRepository userRepository;
    private final EmployeeProfileRepository profileRepository;
    private final Clock clock;

    @Autowired
    public TrainingTrackerService(ModuleEnrollmentRepository enrollmentRepository,
                                  ModuleDailyLogRepository logRepository,
                                  ModuleTrackerRemarkRepository remarkRepository,
                                  TrainingModuleRepository moduleRepository,
                                  UserRepository userRepository, EmployeeProfileRepository profileRepository) {
        this(enrollmentRepository, logRepository, remarkRepository, moduleRepository, userRepository, profileRepository,
                Clock.system(BUSINESS_ZONE));
    }

    TrainingTrackerService(ModuleEnrollmentRepository enrollmentRepository,
                           ModuleDailyLogRepository logRepository,
                           ModuleTrackerRemarkRepository remarkRepository,
                           TrainingModuleRepository moduleRepository,
                           UserRepository userRepository, EmployeeProfileRepository profileRepository, Clock clock) {
        this.enrollmentRepository = enrollmentRepository;
        this.logRepository = logRepository;
        this.remarkRepository = remarkRepository;
        this.moduleRepository = moduleRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.clock = clock;
    }

    @Transactional
    public EnrollmentResponse start(Long moduleId, EnrollmentRequest request, String email) {
        User employee = findEmployee(email);
        if (employee.getAccountStatus() != AccountStatus.APPROVED) {
            throw new InvalidAccountStatusException("Only approved employees can start training");
        }
        LocalDate today = today();
        if (request.startDate().isAfter(today)) {
            throw new InvalidTrackerOperationException("Start date cannot be in the future");
        }
        if (!request.targetEndDate().isAfter(request.startDate())) {
            throw new InvalidTrackerOperationException("Expected completion date must be after the start date");
        }
        TrainingModule module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Training module not found with ID: " + moduleId));
        if (module.getStatus() != TrainingModuleStatus.PUBLISHED) {
            throw new InvalidTrackerOperationException("Only published modules can be started");
        }
        if (enrollmentRepository.existsByEmployeeIdAndTrainingModuleId(employee.getId(), moduleId)) {
            throw new DuplicateEnrollmentException();
        }
        ModuleEnrollment enrollment = new ModuleEnrollment();
        enrollment.setEmployee(employee);
        enrollment.setTrainingModule(module);
        enrollment.setStartDate(request.startDate());
        enrollment.setTargetEndDate(request.targetEndDate());
        try {
            return toEnrollment(enrollmentRepository.saveAndFlush(enrollment));
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateEnrollmentException();
        }
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> myEnrollments(String email) {
        User employee = findEmployee(email);
        return enrollmentRepository.findAllByEmployeeEmailOrderByUpdatedAtDesc(employee.getEmail())
                .stream().map(this::toEnrollment).toList();
    }

    @Transactional(readOnly = true)
    public EnrollmentResponse myEnrollment(Long id, String email) {
        ModuleEnrollment enrollment = findOwnedEnrollment(id, email);
        return toEnrollment(enrollment);
    }

    @Transactional(readOnly = true)
    public List<DailyLogResponse> myLogs(Long enrollmentId, String email) {
        ModuleEnrollment enrollment = findOwnedEnrollment(enrollmentId, email);
        return logRepository.findAllByEnrollmentIdOrderByLogDateAsc(enrollmentId).stream()
                .map(log -> toLog(log, enrollment)).toList();
    }

    @Transactional
    public DailyLogResponse createLog(Long enrollmentId, DailyLogRequest request, String email) {
        ModuleEnrollment enrollment = findOwnedEnrollmentForUpdate(enrollmentId, email);
        ensureActive(enrollment);
        LocalDate logDate = today();
        if (logRepository.findByEnrollmentIdAndLogDate(enrollmentId, logDate).isPresent()) {
            throw new DuplicateDailyLogException();
        }
        ModuleDailyLog log = new ModuleDailyLog();
        log.setEnrollment(enrollment);
        log.setLogDate(logDate);
        apply(log, request);
        try {
            return toLog(logRepository.saveAndFlush(log), enrollment);
        } catch (DataIntegrityViolationException ex) {
            if (isDailyLogDuplicate(ex)) throw new DuplicateDailyLogException();
            throw ex;
        }
    }

    @Transactional
    public DailyLogResponse updateLog(Long enrollmentId, Long logId, DailyLogRequest request, String email) {
        ModuleEnrollment enrollment = findOwnedEnrollmentForUpdate(enrollmentId, email);
        ensureActive(enrollment);
        ModuleDailyLog log = logRepository.findById(logId)
                .filter(existing -> existing.getEnrollment().getId().equals(enrollmentId))
                .orElseThrow(() -> new ResourceNotFoundException("Daily progress entry not found"));
        if (!log.getLogDate().equals(today())) {
            throw new InvalidTrackerOperationException("Daily progress entries can only be edited on their submission date");
        }
        apply(log, request);
        return toLog(logRepository.save(log), enrollment);
    }

    @Transactional
    public EnrollmentResponse complete(Long enrollmentId, String email) {
        ModuleEnrollment enrollment = findOwnedEnrollmentForUpdate(enrollmentId, email);
        ensureActive(enrollment);
        enrollment.setStatus(EnrollmentStatus.COMPLETED);
        return toEnrollment(enrollmentRepository.save(enrollment));
    }

    @Transactional(readOnly = true)
    public Page<EnrollmentResponse> managerEnrollments(int page, int size, Long employeeId, Long moduleId,
                                                       EnrollmentStatus status, LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new InvalidTrackerOperationException("From date must be on or before to date");
        }
        Pageable pageable = pageRequest(page, size);
        return enrollmentRepository.findManagerEnrollments(employeeId, moduleId, status, fromDate, toDate, pageable)
                .map(this::toEnrollment);
    }

    @Transactional(readOnly = true)
    public EnrollmentResponse managerEnrollment(Long id) {
        return toEnrollment(findEnrollment(id));
    }

    @Transactional(readOnly = true)
    public List<DailyLogResponse> managerLogs(Long id) {
        ModuleEnrollment enrollment = findEnrollment(id);
        return logRepository.findAllByEnrollmentIdOrderByLogDateAsc(id).stream()
                .map(log -> toLog(log, enrollment)).toList();
    }

    @Transactional
    public TrackerRemarkResponse addRemark(Long logId, TrackerRemarkRequest request, String managerEmail) {
        ModuleDailyLog log = logRepository.findById(logId)
                .orElseThrow(() -> new ResourceNotFoundException("Daily progress entry not found"));
        User manager = userRepository.findByEmail(managerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Manager account was not found"));
        ModuleTrackerRemark remark = new ModuleTrackerRemark();
        remark.setDailyLog(log);
        remark.setManager(manager);
        remark.setRemark(request.remark().trim());
        return toRemark(remarkRepository.save(remark));
    }

    private User findEmployee(String email) {
        User employee = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Employee account was not found"));
        if (employee.getRole() != UserRole.EMPLOYEE) {
            throw new InvalidAccountStatusException("This operation is only available to employees");
        }
        return employee;
    }

    private ModuleEnrollment findOwnedEnrollment(Long id, String email) {
        ModuleEnrollment enrollment = findEnrollment(id);
        if (!enrollment.getEmployee().getEmail().equalsIgnoreCase(email)) {
            throw new ResourceNotFoundException("Training enrollment not found");
        }
        return enrollment;
    }

    private ModuleEnrollment findOwnedEnrollmentForUpdate(Long id, String email) {
        ModuleEnrollment enrollment = enrollmentRepository.findLockedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Training enrollment not found with ID: " + id));
        if (!enrollment.getEmployee().getEmail().equalsIgnoreCase(email)) {
            throw new ResourceNotFoundException("Training enrollment not found");
        }
        return enrollment;
    }

    private ModuleEnrollment findEnrollment(Long id) {
        return enrollmentRepository.findWithEmployeeAndModuleById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Training enrollment not found with ID: " + id));
    }

    private void ensureActive(ModuleEnrollment enrollment) {
        if (enrollment.getStatus() != EnrollmentStatus.IN_PROGRESS) {
            throw new InvalidTrackerOperationException("This enrollment is not editable");
        }
    }

    private void apply(ModuleDailyLog log, DailyLogRequest request) {
        log.setTopicsCovered(request.topicsCovered().trim());
        log.setLearningSummary(request.learningSummary().trim());
        log.setHoursWorked(request.hoursWorked());
        log.setWorkStatus(request.workStatus());
        log.setBlockers(trimToNull(request.blockers()));
    }

    private EnrollmentResponse toEnrollment(ModuleEnrollment enrollment) {
        var latest = logRepository.findFirstByEnrollmentIdOrderByLogDateDesc(enrollment.getId());
        EmployeeProfile profile = userProfile(enrollment.getEmployee());
        LocalDate lastDate = latest.map(ModuleDailyLog::getLogDate).orElse(null);
        return new EnrollmentResponse(enrollment.getId(), enrollment.getEmployee().getId(),
                enrollment.getEmployee().getFullName(), enrollment.getEmployee().getEmail(),
                profile == null ? null : profile.getEmployeeCode(),
                profile == null ? null : profile.getDepartment(), profile == null ? null : profile.getJobTitle(),
                enrollment.getTrainingModule().getId(), enrollment.getTrainingModule().getTitle(),
                enrollment.getStartDate(), enrollment.getTargetEndDate(), enrollment.getStatus(),
                latest.map(ModuleDailyLog::getWorkStatus).orElse(null),
                logRepository.countByEnrollmentId(enrollment.getId()), lastDate,
                enrollment.getStatus() == EnrollmentStatus.IN_PROGRESS && (lastDate == null || lastDate.isBefore(today())),
                enrollment.getStatus() == EnrollmentStatus.IN_PROGRESS && enrollment.getTargetEndDate().isBefore(today()),
                enrollment.getCreatedAt(), enrollment.getUpdatedAt());
    }

    private EmployeeProfile userProfile(User user) {
        // Profiles are optional; the user identity remains the canonical employee record.
        return profileRepository.findByUserId(user.getId()).orElse(null);
    }

    private DailyLogResponse toLog(ModuleDailyLog log, ModuleEnrollment enrollment) {
        List<TrackerRemarkResponse> remarks = remarkRepository.findAllByDailyLogIdOrderByCreatedAtAscIdAsc(log.getId())
                .stream().map(this::toRemark).toList();
        boolean editable = enrollment.getStatus() == EnrollmentStatus.IN_PROGRESS && log.getLogDate().equals(today());
        return new DailyLogResponse(log.getId(), log.getLogDate(),
                (int) ChronoUnit.DAYS.between(enrollment.getStartDate(), log.getLogDate()) + 1,
                log.getTopicsCovered(), log.getLearningSummary(), log.getHoursWorked(), log.getWorkStatus(),
                log.getBlockers(), log.getSubmittedAt(), log.getUpdatedAt(), editable, remarks);
    }

    private TrackerRemarkResponse toRemark(ModuleTrackerRemark remark) {
        return new TrackerRemarkResponse(remark.getId(), remark.getManager().getId(),
                remark.getManager().getFullName(), remark.getRemark(), remark.getCreatedAt());
    }

    private LocalDate today() { return LocalDate.now(clock.withZone(BUSINESS_ZONE)); }

    private boolean isDailyLogDuplicate(DataIntegrityViolationException exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException constraintViolation) {
                String constraintName = constraintViolation.getConstraintName();
                return constraintName != null && constraintName.replace("`", "").replace("\"", "")
                        .toLowerCase(java.util.Locale.ROOT).endsWith("uk_module_daily_logs_enrollment_date");
            }
            cause = cause.getCause();
        }
        return false;
    }

    private Pageable pageRequest(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new InvalidTrackerOperationException("Page must be non-negative and size must be between 1 and 100");
        }
        return PageRequest.of(page, size);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static class DuplicateEnrollmentException extends RuntimeException {
        public DuplicateEnrollmentException() { super("You are already enrolled in this training module"); }
    }
    public static class DuplicateDailyLogException extends RuntimeException {
        public DuplicateDailyLogException() { super("A daily progress entry has already been submitted for today"); }
    }
}
