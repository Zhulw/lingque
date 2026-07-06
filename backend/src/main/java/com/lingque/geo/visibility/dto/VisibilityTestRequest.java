package com.lingque.geo.visibility.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record VisibilityTestRequest(
        @NotBlank(message = "品牌名称不能为空")
        @Size(max = 80, message = "品牌名称过长")
        String brandName,

        @Size(max = 120, message = "行业关键词过长")
        String industry,

        @NotBlank(message = "测试问题不能为空")
        @Size(max = 1000, message = "测试问题过长")
        String question,

        List<String> competitors
) {
}
