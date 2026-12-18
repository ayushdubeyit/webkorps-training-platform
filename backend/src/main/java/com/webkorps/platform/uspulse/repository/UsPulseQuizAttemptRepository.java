package com.webkorps.platform.uspulse.repository;

import com.webkorps.platform.uspulse.entity.UsPulseQuizAttempt;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsPulseQuizAttemptRepository extends JpaRepository<UsPulseQuizAttempt, Long> {
    Page<UsPulseQuizAttempt> findByUserIdOrderByAttemptedAtDesc(Long userId, Pageable pageable);
}
