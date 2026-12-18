package com.webkorps.platform.uspulse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity @Table(name = "us_pulse_quiz_options")
@Getter @Setter @NoArgsConstructor
public class UsPulseQuizOption {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private UsPulseQuizQuestion question;
    @Column(name = "option_text", nullable = false, length = 600)
    private String optionText;
    @Column(nullable = false)
    private boolean correct;
}
