package com.lingque.geo.tenant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TenantUpdateRequest(
    @NotBlank(message = "企业名称不能为空")
    @Size(max = 128, message = "企业名称不能超过128个字符")
    String name,
    String shortName,
    String industry,
    String contactName,
    String contactPhone,
    String contactEmail,
    String status,
    String remark,
    String logoUrl,
    String website,
    String scale,
    String description,
    String region,
    String timezone,
    String brandColor
) {
}
