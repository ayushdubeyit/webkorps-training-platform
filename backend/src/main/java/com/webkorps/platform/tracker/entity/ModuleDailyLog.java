package com.webkorps.platform.tracker.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "module_daily_logs", uniqueConstraints = @UniqueConstraint(
        name = "uk_module_daily_logs_enrollment_date", columnNames = {"enrollment_id", "log_date"}))
@Getter @Setter @NoArgsConstructor
public class ModuleDailyLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false, updatable = false)
    private ModuleEnrollment enrollment;

    @Column(name = "log_date", nullable = false, updatable = false)
    private LocalDate logDate;

    @Column(name = "topics_covered", nullable = false, length = 2000)
    private String topicsCovered;

    @Column(name = "learning_summary", nullable = false, length = 5000)
    private String learningSummary;

    @Column(name = "hours_worked", nullable = false, precision = 4, scale = 2)
    private BigDecimal hoursWorked;

    @Enumerated(EnumType.STRING)
    @Column(name = "work_status", length = 20)
    private WorkStatus workStatus;

    @Column(length = 3000)
    private String blockers;

    @CreationTimestamp @Column(name = "submitted_at", nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    @UpdateTimestamp @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
