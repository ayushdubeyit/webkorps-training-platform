package com.webkorps.platform.tracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TrackerRemarkRequest(@NotBlank @Size(max = 2000) String remark) { }
