package com.lingque.geo.alert.dto;

import com.lingque.geo.alert.entity.AlertRuleEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AlertRuleResponse(
    Long id,
    String name,
    String alertType,
    BigDecimal thresholdValue,
    String thresholdOperator,
    Long targetCompetitorId,
    String notifyChannel,
    Boolean isActive,
    Integer cooldownMinutes,
    LocalDateTime lastTriggeredAt,
    LocalDateTime createdAt
) {
    public static AlertRuleResponse from(AlertRuleEntity e) {
        return new AlertRuleResponse(
            e.getId(), e.getName(), e.getAlertType(),
            e.getThresholdValue(), e.getThresholdOperator(),
            e.getTargetCompetitorId(), e.getNotifyChannel(),
            e.getIsActive(), e.getCooldownMinutes(),
            e.getLastTriggeredAt(), e.getCreatedAt()
        );
    }
}
