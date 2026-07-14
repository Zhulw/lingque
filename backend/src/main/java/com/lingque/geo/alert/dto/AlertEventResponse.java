package com.lingque.geo.alert.dto;

import com.lingque.geo.alert.entity.AlertEventEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AlertEventResponse(
    Long id,
    Long ruleId,
    String alertType,
    String title,
    String content,
    String severity,
    BigDecimal metricValue,
    BigDecimal thresholdValue,
    Long relatedRunId,
    Long relatedCompetitorId,
    String status,
    LocalDateTime acknowledgedAt,
    LocalDateTime createdAt
) {
    public static AlertEventResponse from(AlertEventEntity e) {
        return new AlertEventResponse(
            e.getId(), e.getRuleId(), e.getAlertType(),
            e.getTitle(), e.getContent(), e.getSeverity(),
            e.getMetricValue(), e.getThresholdValue(),
            e.getRelatedRunId(), e.getRelatedCompetitorId(),
            e.getStatus(), e.getAcknowledgedAt(), e.getCreatedAt()
        );
    }
}
