package com.lingque.geo.brand.dto;

public record BrandProfileUpdateRequest(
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
    String status
) {
}
