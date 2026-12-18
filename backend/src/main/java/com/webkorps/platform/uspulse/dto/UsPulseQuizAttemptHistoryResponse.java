package com.webkorps.platform.uspulse.dto;

import java.time.LocalDateTime;
import java.util.List;

public record UsPulseQuizAttemptHistoryResponse(Long attemptId, Long questionId,
                                                String category, String questionText,
                                                boolean correct, List<Long> selectedOptionIds,
                                                LocalDateTime attemptedAt) {}
