package com.webkorps.platform.uspulse.dto;

import java.time.LocalDateTime;
import java.util.List;

public record UsPulseQuizResultResponse(Long attemptId, Long questionId, boolean correct,
                                        int scorePercentage, int correctAnswers, int totalQuestions,
                                        String explanation, List<Long> correctOptionIds,
                                        LocalDateTime attemptedAt) {}
