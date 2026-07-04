package com.lingque.geo.eeat.dto;

import jakarta.validation.constraints.NotBlank;

public record EeatAssessmentCreateRequest(
    @NotBlank(message = "任务名称不能为空")
    String name,

    @NotBlank(message = "品牌名称不能为空")
    String brandName,

    String websiteUrl,

    String industry,

    String contentSummary
) {
}
