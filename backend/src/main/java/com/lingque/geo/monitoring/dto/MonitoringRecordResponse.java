package com.lingque.geo.monitoring.dto;

import com.lingque.geo.monitoring.entity.MonitoringRecordEntity;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record MonitoringRecordResponse(
    Long id,
    Long tenantId,
    String platform,
    BigDecimal mentionRate,
    BigDecimal recommendRate,
    Integer totalMentions,
    Integer positiveMentions,
    Integer negativeMentions,
    Integer neutralMentions,
    OffsetDateTime recordedAt,
    OffsetDateTime createdAt
) {
  public static MonitoringRecordResponse from(MonitoringRecordEntity entity) {
    return new MonitoringRecordResponse(
        entity.id,
        entity.tenantId,
        entity.platform,
        entity.mentionRate,
        entity.recommendRate,
        entity.totalMentions,
        entity.positiveMentions,
        entity.negativeMentions,
        entity.neutralMentions,
        entity.recordedAt,
        entity.createdAt
    );
  }
}
