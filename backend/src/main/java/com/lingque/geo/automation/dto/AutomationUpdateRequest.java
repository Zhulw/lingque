package com.lingque.geo.automation.dto;

public record AutomationUpdateRequest(
    String name,
    String description,
    String triggerType,
    String triggerConfig,
    String actionType,
    String actionConfig,
    String status
) {
}
