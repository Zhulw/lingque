package com.lingque.geo.system.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

public record SystemSettingsUpdateRequest(
    @Min(1) @Max(20) Integer concurrencyLimit,
    @Min(0) @Max(100) Integer visibilityThreshold,
    @Pattern(regexp = "low|medium|high") String competitorSensitivity,
    @Min(7) @Max(730) Integer dataRetentionDays
) {}
