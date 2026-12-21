package com.webkorps.platform.tracker.repository;

import com.webkorps.platform.tracker.entity.ModuleTrackerRemark;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ModuleTrackerRemarkRepository extends JpaRepository<ModuleTrackerRemark, Long> {
    List<ModuleTrackerRemark> findAllByDailyLogIdOrderByCreatedAtAscIdAsc(Long dailyLogId);
}
