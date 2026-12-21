package com.webkorps.platform.uspulse.dto;

import java.util.List;

public record UsPulseQuizQuestionResponse(Long id, String category, String difficulty,
                                          String questionText, List<UsPulseQuizOptionResponse> options) {}
