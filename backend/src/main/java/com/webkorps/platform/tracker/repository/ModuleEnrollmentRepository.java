package com.webkorps.platform.tracker.repository;

import com.webkorps.platform.tracker.entity.EnrollmentStatus;
import com.webkorps.platform.tracker.entity.ModuleEnrollment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ModuleEnrollmentRepository extends JpaRepository<ModuleEnrollment, Long> {
    boolean existsByEmployeeIdAndTrainingModuleId(Long employeeId, Long moduleId);
    List<ModuleEnrollment> findAllByEmployeeEmailOrderByUpdatedAtDesc(String email);

    @EntityGraph(attributePaths = {"employee", "trainingModule"})
    Optional<ModuleEnrollment> findWithEmployeeAndModuleById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"employee", "trainingModule"})
    @Query("SELECT e FROM ModuleEnrollment e WHERE e.id = :id")
    Optional<ModuleEnrollment> findLockedById(@Param("id") Long id);

    @Query(value = """
            SELECT e FROM ModuleEnrollment e
            JOIN e.employee u
            JOIN e.trainingModule m
            WHERE (:employeeId IS NULL OR u.id = :employeeId)
              AND (:moduleId IS NULL OR m.id = :moduleId)
              AND (:status IS NULL OR e.status = :status)
              AND (:fromDate IS NULL OR e.startDate >= :fromDate)
              AND (:toDate IS NULL OR e.startDate <= :toDate)
            ORDER BY e.updatedAt DESC, e.id DESC
            """, countQuery = """
            SELECT COUNT(e) FROM ModuleEnrollment e
            JOIN e.employee u
            JOIN e.trainingModule m
            WHERE (:employeeId IS NULL OR u.id = :employeeId)
              AND (:moduleId IS NULL OR m.id = :moduleId)
              AND (:status IS NULL OR e.status = :status)
              AND (:fromDate IS NULL OR e.startDate >= :fromDate)
              AND (:toDate IS NULL OR e.startDate <= :toDate)
            """)
    Page<ModuleEnrollment> findManagerEnrollments(@Param("employeeId") Long employeeId,
                                                   @Param("moduleId") Long moduleId,
                                                   @Param("status") EnrollmentStatus status,
                                                   @Param("fromDate") LocalDate fromDate,
                                                   @Param("toDate") LocalDate toDate,
                                                   Pageable pageable);
}
