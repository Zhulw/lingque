package com.lingque.geo.optimizer.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record OptimizerTaskCreateRequest(
    @NotBlank(message = "任务名称不能为空")
    String name,

    @NotBlank(message = "品牌名称不能为空")
    String brandName,

    String industry,

    List<String> targetKeywords,

    Long visibilityRunId
) {
}
