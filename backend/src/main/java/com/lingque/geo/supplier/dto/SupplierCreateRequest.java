package com.lingque.geo.supplier.dto;

import jakarta.validation.constraints.NotBlank;

public record SupplierCreateRequest(
    @NotBlank(message = "供应商编码不能为空")
    String code,
    @NotBlank(message = "供应商名称不能为空")
    String name,
    @NotBlank(message = "供应商类型不能为空")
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
