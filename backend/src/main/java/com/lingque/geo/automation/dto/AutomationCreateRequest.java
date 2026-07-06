package com.lingque.geo.automation.dto;

import jakarta.validation.constraints.NotBlank;

public record AutomationCreateRequest(
    @NotBlank(message = "任务名称不能为空")
    String name,
    String description,
    @NotBlank(message = "触发器类型不能为空")
    String triggerType,
    String triggerConfig,
    @NotBlank(message = "动作类型不能为空")
    String actionType,
    String actionConfig,
    String status
) {
}
