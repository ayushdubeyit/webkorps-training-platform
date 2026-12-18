package com.webkorps.platform.uspulse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity @Table(name = "us_pulse_quiz_questions")
@Getter @Setter @NoArgsConstructor
public class UsPulseQuizQuestion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 40)
    private String category;
    @Column(nullable = false, length = 20)
    private String difficulty;
    @Column(name = "question_text", nullable = false, length = 1200)
    private String questionText;
    @Column(nullable = false, length = 2000)
    private String explanation;
    @Column(nullable = false)
    private boolean active = true;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
