package com.lingque.geo.supplier.dto;

public record SupplierUpdateRequest(
    String code,
    String name,
    String type,
    String baseUrl,
    String apiDocUrl,
    String apiKey,
    String apiSecret,
    String signType,
    String healthPath,
    String mediaListPath,
    String orderCreatePath,
    String orderStatusPath,
    Integer priority,
    Boolean isActive,
    String description
) {
}
