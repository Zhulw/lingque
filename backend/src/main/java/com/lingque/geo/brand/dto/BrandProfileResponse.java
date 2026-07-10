package com.lingque.geo.brand.dto;

import com.lingque.geo.brand.entity.BrandProfileEntity;
import java.time.OffsetDateTime;

public record BrandProfileResponse(
    Long id,
    Long tenantId,
    String brandName,
    String companyName,
    Long logoFileId,
    String logoUrl,
    String website,
    String industry,
    String mainProducts,
    String targetCustomers,
    String coreAdvantages,
    String competitors,
    String brandTone,
    String forbiddenWords,
    String brandVoice,
    String status,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
  public static BrandProfileResponse from(BrandProfileEntity entity) {
    return new BrandProfileResponse(
        entity.id,
        entity.tenantId,
        entity.brandName,
        entity.companyName,
        entity.logoFileId,
        entity.logoUrl,
        entity.website,
        entity.industry,
        entity.mainProducts,
        entity.targetCustomers,
        entity.coreAdvantages,
        entity.competitors,
        entity.brandTone,
        entity.forbiddenWords,
        entity.brandVoice,
        entity.status,
        entity.createdAt,
        entity.updatedAt
    );
  }
}
