CREATE TABLE module_enrollments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    module_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    target_end_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_module_enrollments_employee FOREIGN KEY (employee_id) REFERENCES users(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_module_enrollments_module FOREIGN KEY (module_id) REFERENCES training_modules(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT uk_module_enrollments_employee_module UNIQUE (employee_id, module_id),
    CONSTRAINT chk_module_enrollments_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'PAUSED')),
    CONSTRAINT chk_module_enrollments_dates CHECK (target_end_date > start_date),
    KEY idx_module_enrollments_employee_status (employee_id, status),
    KEY idx_module_enrollments_module (module_id),
    KEY idx_module_enrollments_target_end (target_end_date, status)
) ENGINE=InnoDB;

CREATE TABLE module_daily_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    enrollment_id BIGINT NOT NULL,
    log_date DATE NOT NULL,
    topics_covered VARCHAR(2000) NOT NULL,
    learning_summary VARCHAR(5000) NOT NULL,
    hours_spent DECIMAL(4,2) NOT NULL,
    progress_percentage INT NOT NULL,
    blockers VARCHAR(3000),
    next_day_plan VARCHAR(3000),
    submitted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_module_daily_logs_enrollment FOREIGN KEY (enrollment_id) REFERENCES module_enrollments(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT uk_module_daily_logs_enrollment_date UNIQUE (enrollment_id, log_date),
    CONSTRAINT chk_module_daily_logs_hours CHECK (hours_spent >= 0 AND hours_spent <= 24),
    CONSTRAINT chk_module_daily_logs_progress CHECK (progress_percentage BETWEEN 0 AND 100),
    KEY idx_module_daily_logs_date (log_date)
) ENGINE=InnoDB;

CREATE TABLE module_tracker_remarks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    daily_log_id BIGINT NOT NULL,
    manager_id BIGINT NOT NULL,
    remark VARCHAR(2000) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_module_tracker_remarks_log FOREIGN KEY (daily_log_id) REFERENCES module_daily_logs(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_module_tracker_remarks_manager FOREIGN KEY (manager_id) REFERENCES users(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    KEY idx_module_tracker_remarks_log_created (daily_log_id, created_at)
) ENGINE=InnoDB;
