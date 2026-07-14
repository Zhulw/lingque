package com.lingque.geo.brand.dto;

import jakarta.validation.constraints.NotBlank;

public record BrandProfileCreateRequest(
    @NotBlank(message = "品牌名称不能为空")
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
    String brandVoice
) {
}
