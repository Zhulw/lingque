package com.lingque.geo.media.dto;

import com.lingque.geo.media.MediaCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public record MediaOutletCreateRequest(
    @NotBlank(message = "媒体编码不能为空")
    String code,
    @NotBlank(message = "媒体名称不能为空")
    String name,
    @NotNull(message = "媒体分类不能为空")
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
