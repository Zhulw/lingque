package com.lingque.geo.system.dto;

public record SystemSettingsResponse(
    int concurrencyLimit,
    int visibilityThreshold,
    String competitorSensitivity,
    int dataRetentionDays
) {

  public static SystemSettingsResponse defaults() {
    return new SystemSettingsResponse(5, 30, "medium", 90);
  }
}
