package com.webkorps.platform.tracker.service;

import com.webkorps.platform.common.exception.InvalidAccountStatusException;
import com.webkorps.platform.common.exception.ResourceNotFoundException;
import com.webkorps.platform.identity.entity.User;
import com.webkorps.platform.identity.entity.enums.AccountStatus;
import com.webkorps.platform.identity.entity.enums.UserRole;
import com.webkorps.platform.identity.repository.EmployeeProfileRepository;
import com.webkorps.platform.identity.repository.UserRepository;
import com.webkorps.platform.tracker.dto.DailyLogRequest;
import com.webkorps.platform.tracker.dto.EnrollmentRequest;
import com.webkorps.platform.tracker.entity.EnrollmentStatus;
import com.webkorps.platform.tracker.entity.ModuleEnrollment;
import com.webkorps.platform.tracker.repository.ModuleDailyLogRepository;
import com.webkorps.platform.tracker.repository.ModuleEnrollmentRepository;
import com.webkorps.platform.tracker.repository.ModuleTrackerRemarkRepository;
import com.webkorps.platform.training.module.repository.TrainingModuleRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TrainingTrackerServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);
    private static final String EMPLOYEE_EMAIL = "employee@example.com";

    @Mock ModuleEnrollmentRepository enrollmentRepository;
    @Mock ModuleDailyLogRepository logRepository;
    @Mock ModuleTrackerRemarkRepository remarkRepository;
    @Mock TrainingModuleRepository moduleRepository;
    @Mock UserRepository userRepository;
    @Mock EmployeeProfileRepository profileRepository;

    private TrainingTrackerService service;
    private User employee;
    private ModuleEnrollment enrollment;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZoneId.of("Asia/Kolkata"));
        service = new TrainingTrackerService(enrollmentRepository, logRepository, remarkRepository,
                moduleRepository, userRepository, profileRepository, clock);
        employee = new User();
        employee.setId(7L);
        employee.setEmail(EMPLOYEE_EMAIL);
        employee.setRole(UserRole.EMPLOYEE);
        employee.setAccountStatus(AccountStatus.APPROVED);
        enrollment = new ModuleEnrollment();
        enrollment.setId(23L);
        enrollment.setEmployee(employee);
        enrollment.setStartDate(TODAY.minusDays(2));
        enrollment.setTargetEndDate(TODAY.plusDays(10));
        enrollment.setStatus(EnrollmentStatus.IN_PROGRESS);
    }

    @Test
    void refusesFutureStartDateUsingBusinessClock() {
        when(userRepository.findByEmail(EMPLOYEE_EMAIL)).thenReturn(Optional.of(employee));
        assertThrows(InvalidTrackerOperationException.class,
                () -> service.start(4L, new EnrollmentRequest(TODAY.plusDays(1), TODAY.plusDays(2)), EMPLOYEE_EMAIL));
    }

    @Test
    void springCanSelectTheProductionConstructor() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean(ModuleEnrollmentRepository.class, () -> mock(ModuleEnrollmentRepository.class));
            context.registerBean(ModuleDailyLogRepository.class, () -> mock(ModuleDailyLogRepository.class));
            context.registerBean(ModuleTrackerRemarkRepository.class, () -> mock(ModuleTrackerRemarkRepository.class));
            context.registerBean(TrainingModuleRepository.class, () -> mock(TrainingModuleRepository.class));
            context.registerBean(UserRepository.class, () -> mock(UserRepository.class));
            context.registerBean(EmployeeProfileRepository.class, () -> mock(EmployeeProfileRepository.class));
            context.register(TrainingTrackerService.class);
            context.refresh();

            assertNotNull(context.getBean(TrainingTrackerService.class));
        }
    }

    @Test
    void refusesUnapprovedEmployee() {
        employee.setAccountStatus(AccountStatus.PENDING);
        when(userRepository.findByEmail(EMPLOYEE_EMAIL)).thenReturn(Optional.of(employee));
        assertThrows(InvalidAccountStatusException.class,
                () -> service.start(4L, new EnrollmentRequest(TODAY, TODAY.plusDays(1)), EMPLOYEE_EMAIL));
    }

    @Test
    void refusesSecondDailyEntryForBusinessCalendarDay() {
        when(enrollmentRepository.findLockedById(23L)).thenReturn(Optional.of(enrollment));
        when(logRepository.findByEnrollmentIdAndLogDate(23L, TODAY)).thenReturn(Optional.of(new com.webkorps.platform.tracker.entity.ModuleDailyLog()));

        assertThrows(TrainingTrackerService.DuplicateDailyLogException.class,
                () -> service.createLog(23L, validLog(), EMPLOYEE_EMAIL));
    }

    @Test
    void assignsDailyLogDateFromBusinessClock() {
        when(enrollmentRepository.findLockedById(23L)).thenReturn(Optional.of(enrollment));
        when(logRepository.findByEnrollmentIdAndLogDate(23L, TODAY)).thenReturn(Optional.empty());
        when(logRepository.saveAndFlush(any())).thenAnswer(invocation -> {
            var log = (com.webkorps.platform.tracker.entity.ModuleDailyLog) invocation.getArgument(0);
            log.setId(31L);
            return log;
        });
        when(remarkRepository.findAllByDailyLogIdOrderByCreatedAtAscIdAsc(31L)).thenReturn(java.util.List.of());

        var response = service.createLog(23L, validLog(), EMPLOYEE_EMAIL);

        org.junit.jupiter.api.Assertions.assertEquals(TODAY, response.logDate());
        verify(logRepository).findByEnrollmentIdAndLogDate(23L, TODAY);
    }

    @Test
    void reportsDatabaseRaceOnDailyLogUniqueConstraintAsDuplicate() {
        ConstraintViolationException violation = mock(ConstraintViolationException.class);
        when(violation.getConstraintName()).thenReturn("uk_module_daily_logs_enrollment_date");
        when(enrollmentRepository.findLockedById(23L)).thenReturn(Optional.of(enrollment));
        when(logRepository.findByEnrollmentIdAndLogDate(23L, TODAY)).thenReturn(Optional.empty());
        when(logRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate", violation));

        assertThrows(TrainingTrackerService.DuplicateDailyLogException.class,
                () -> service.createLog(23L, validLog(), EMPLOYEE_EMAIL));
    }

    @Test
    void doesNotMisreportOtherDatabaseConstraintFailuresAsDuplicateEntries() {
        DataIntegrityViolationException failure = new DataIntegrityViolationException("column constraint failed");
        when(enrollmentRepository.findLockedById(23L)).thenReturn(Optional.of(enrollment));
        when(logRepository.findByEnrollmentIdAndLogDate(23L, TODAY)).thenReturn(Optional.empty());
        when(logRepository.saveAndFlush(any())).thenThrow(failure);

        assertThrows(DataIntegrityViolationException.class,
                () -> service.createLog(23L, validLog(), EMPLOYEE_EMAIL));
    }

    @Test
    void hidesAnotherEmployeesEnrollment() {
        when(enrollmentRepository.findWithEmployeeAndModuleById(23L)).thenReturn(Optional.of(enrollment));
        assertThrows(ResourceNotFoundException.class, () -> service.myEnrollment(23L, "other@example.com"));
    }

    @Test
    void refusesLogsAfterCompletion() {
        enrollment.setStatus(EnrollmentStatus.COMPLETED);
        when(enrollmentRepository.findLockedById(23L)).thenReturn(Optional.of(enrollment));
        assertThrows(InvalidTrackerOperationException.class,
                () -> service.createLog(23L, validLog(), EMPLOYEE_EMAIL));
    }

    @Test
    void refusesEditingAPreviousCalendarDay() {
        var previousLog = new com.webkorps.platform.tracker.entity.ModuleDailyLog();
        previousLog.setId(31L);
        previousLog.setEnrollment(enrollment);
        previousLog.setLogDate(TODAY.minusDays(1));
        when(enrollmentRepository.findLockedById(23L)).thenReturn(Optional.of(enrollment));
        when(logRepository.findById(31L)).thenReturn(Optional.of(previousLog));

        assertThrows(InvalidTrackerOperationException.class,
                () -> service.updateLog(23L, 31L, validLog(), EMPLOYEE_EMAIL));
    }

    private DailyLogRequest validLog() {
        return new DailyLogRequest("Topics", "Learned", new BigDecimal("7.50"),
                com.webkorps.platform.tracker.entity.WorkStatus.DEPLOYED, null);
    }
}
