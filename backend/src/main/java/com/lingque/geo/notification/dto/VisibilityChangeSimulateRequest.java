package com.lingque.geo.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 可见度变化模拟请求（用于测试验证通知功能）
 */
public record VisibilityChangeSimulateRequest(
    @NotNull(message = "租户ID不能为空")
    Long tenantId,

    @NotNull(message = "用户ID不能为空")
    Long userId,

    @NotBlank(message = "品牌名不能为空")
    String brandName,

    @NotBlank(message = "变化类型不能为空（increase/decrease/replaced）")
    String changeType,

    double oldValue,

    double newValue,

    @NotBlank(message = "关键词不能为空")
    String keyword,

    String competitorName
) {
}