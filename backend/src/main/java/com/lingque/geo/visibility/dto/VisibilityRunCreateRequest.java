package com.lingque.geo.visibility.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record VisibilityRunCreateRequest(
        @NotBlank(message = "任务名称不能为空")
        @Size(max = 160, message = "任务名称过长")
        String name,

        @NotBlank(message = "品牌名称不能为空")
        @Size(max = 120, message = "品牌名称过长")
        String brandName,

        Long brandId,

        List<String> brandAliases,

        @Size(max = 255, message = "品牌官网域名过长")
        String brandDomain,

        @Size(max = 160, message = "行业方向过长")
        String industry,

        @Size(max = 255, message = "目标客户过长")
        String targetCustomer,

        @Size(max = 64, message = "目标地区过长")
        String region,

        List<String> keywords,

        List<String> competitors,

        @NotEmpty(message = "检测平台不能为空")
        List<String> providers,

        @NotEmpty(message = "检测问题不能为空")
        List<String> prompts
) {
}
