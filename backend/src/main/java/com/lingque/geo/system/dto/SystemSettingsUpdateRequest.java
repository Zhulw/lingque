package com.lingque.geo.system.dto;

public record SystemSettingsUpdateRequest(
    Integer concurrencyLimit,
    Integer visibilityThreshold,
    String competitorSensitivity,
    Integer dataRetentionDays
) {}
