package com.lingque.geo.automation.dto;

import com.lingque.geo.automation.entity.AutomationEntity;
import java.time.OffsetDateTime;

public record AutomationResponse(
    Long id,
    Long tenantId,
    String name,
    String description,
    String triggerType,
    String triggerConfig,
    String actionType,
    String actionConfig,
    String status,
    OffsetDateTime lastRunAt,
    OffsetDateTime nextRunAt,
    Long runCount,
    Long successCount,
    Long failCount,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
    public static AutomationResponse from(AutomationEntity entity) {
        return new AutomationResponse(
            entity.id,
            entity.tenantId,
            entity.name,
            entity.description,
            entity.triggerType,
            entity.triggerConfig,
            entity.actionType,
            entity.actionConfig,
            entity.status,
            entity.lastRunAt,
            entity.nextRunAt,
            entity.runCount,
            entity.successCount,
            entity.failCount,
            entity.createdAt,
            entity.updatedAt
        );
    }
}
