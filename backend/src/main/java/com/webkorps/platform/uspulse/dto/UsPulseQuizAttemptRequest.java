package com.webkorps.platform.uspulse.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UsPulseQuizAttemptRequest(@NotEmpty(message = "Select at least one answer")
                                        @Size(max = 10, message = "Too many selected answers")
                                        List<@NotNull @Positive Long> optionIds) {}
