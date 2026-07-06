package com.lingque.geo.media.dto;

import com.lingque.geo.media.MediaCategory;
import com.lingque.geo.media.entity.MediaOutletEntity;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;

public record MediaOutletResponse(
    Long id,
    String code,
    String name,
    MediaCategory category,
    String region,
    List<String> tags,
    List<String> platforms,
    BigDecimal price,
    String deliveryTime,
    String notes,
    Boolean isAvailable,
    Boolean supportsUrl,
    Boolean supportsContact,
    Boolean supportsImage,
    Boolean isSelfMedia,
    String supplierCode,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
  public static MediaOutletResponse from(MediaOutletEntity entity) {
    List<String> tagsList = entity.tags != null ? Arrays.asList(entity.tags.split(",")) : List.of();
    List<String> platformsList = entity.platforms != null ? Arrays.asList(entity.platforms.split(",")) : List.of();

    return new MediaOutletResponse(
        entity.id,
        entity.code,
        entity.name,
        entity.category != null ? MediaCategory.valueOf(entity.category) : null,
        entity.region,
        tagsList,
        platformsList,
        entity.price,
        entity.deliveryTime,
        entity.notes,
        entity.isAvailable,
        entity.supportsUrl,
        entity.supportsContact,
        entity.supportsImage,
        entity.isSelfMedia,
        entity.supplierCode,
        entity.createdAt,
        entity.updatedAt
    );
  }
}
