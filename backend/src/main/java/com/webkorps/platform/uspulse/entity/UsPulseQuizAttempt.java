package com.webkorps.platform.uspulse.entity;

import com.webkorps.platform.identity.entity.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity @Table(name = "us_pulse_quiz_attempts")
@Getter @Setter @NoArgsConstructor
public class UsPulseQuizAttempt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private UsPulseQuizQuestion question;
    @Column(name = "selected_option_ids", nullable = false, length = 500)
    private String selectedOptionIds;
    @Column(nullable = false)
    private boolean correct;
    @Column(name = "attempted_at", nullable = false, updatable = false)
    private LocalDateTime attemptedAt;
}
