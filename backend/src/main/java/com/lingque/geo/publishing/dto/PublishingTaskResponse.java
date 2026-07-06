package com.lingque.geo.publishing.dto;

import com.lingque.geo.publishing.entity.PublishingTaskEntity;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PublishingTaskResponse(
    Long id,
    Long tenantId,
    Long articleId,
    Long mediaOutletId,
    String status,
    String title,
    String content,
    BigDecimal price,
    Long publisherId,
    String publishUrl,
    String errorMessage,
    String supplierOrderId,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
  public static PublishingTaskResponse from(PublishingTaskEntity entity) {
    return new PublishingTaskResponse(
        entity.id,
        entity.tenantId,
        entity.articleId,
        entity.mediaOutletId,
        entity.status,
        entity.title,
        entity.content,
        entity.price,
        entity.publisherId,
        entity.publishUrl,
        entity.errorMessage,
        entity.supplierOrderId,
        entity.createdAt,
        entity.updatedAt
    );
  }
}
