ALTER TABLE module_daily_logs
    DROP CHECK chk_module_daily_logs_progress,
    DROP CHECK chk_module_daily_logs_hours,
    RENAME COLUMN progress_percentage TO legacy_progress_percentage,
    RENAME COLUMN next_day_plan TO legacy_next_day_plan,
    RENAME COLUMN hours_spent TO hours_worked,
    ADD COLUMN work_status VARCHAR(20) NULL AFTER hours_worked,
    ADD CONSTRAINT chk_module_daily_logs_hours_worked
        CHECK (hours_worked >= 0 AND hours_worked <= 24),
    ADD CONSTRAINT chk_module_daily_logs_work_status
        CHECK (work_status IS NULL OR work_status IN ('BENCH', 'DEPLOYED'));
