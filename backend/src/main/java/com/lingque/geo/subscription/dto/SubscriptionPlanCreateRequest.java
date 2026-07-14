package com.lingque.geo.subscription.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.Map;

public record SubscriptionPlanCreateRequest(
    @NotBlank(message = "套餐名称不能为空")
    String name,
    @NotBlank(message = "套餐简称不能为空")
    String shortName,
    String description,
    @NotNull(message = "价格不能为空")
    BigDecimal price,
    String billingCycle,
    String status,
    Long aiVisibilityCheckQuota,
    Long articleGenerateQuota,
    Long crawlerTaskQuota,
    Long eeatAssessmentQuota,
    Long contentOptimizerQuota,
    Long brandKnowledgeAssetQuota,
    Long mediaStorageQuotaMb,
    Integer maxUsers,
    Long apiRequestQuota,
    Integer priority,
    String features,
    Map<String, Long> quotas
) {
}
