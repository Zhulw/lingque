package com.lingque.geo.media.dto;

import com.lingque.geo.media.MediaCategory;
import java.math.BigDecimal;
import java.util.List;

public record MediaOutletUpdateRequest(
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
    String supplierCode
) {
}
