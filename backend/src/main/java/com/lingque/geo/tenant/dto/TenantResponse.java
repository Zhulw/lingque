package com.lingque.geo.tenant.dto;

import com.lingque.geo.tenant.entity.TenantEntity;
import java.time.OffsetDateTime;

public record TenantResponse(
    String id,
    String name,
    String shortName,
    String industry,
    String contactName,
    String contactPhone,
    String contactEmail,
    String status,
    String remark,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {

  public static TenantResponse from(TenantEntity entity) {
    return new TenantResponse(
        String.valueOf(entity.id),
        entity.name,
        entity.shortName,
        entity.industry,
        entity.contactName,
        entity.contactPhone,
        entity.contactEmail,
        entity.status,
        entity.remark,
        entity.createdAt,
        entity.updatedAt
    );
  }
}
