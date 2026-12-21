package com.webkorps.platform.tracker.repository;

import com.webkorps.platform.tracker.entity.ModuleDailyLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ModuleDailyLogRepository extends JpaRepository<ModuleDailyLog, Long> {
    List<ModuleDailyLog> findAllByEnrollmentIdOrderByLogDateAsc(Long enrollmentId);
    Optional<ModuleDailyLog> findByEnrollmentIdAndLogDate(Long enrollmentId, LocalDate logDate);
    long countByEnrollmentId(Long enrollmentId);
    Optional<ModuleDailyLog> findFirstByEnrollmentIdOrderByLogDateDesc(Long enrollmentId);
}
