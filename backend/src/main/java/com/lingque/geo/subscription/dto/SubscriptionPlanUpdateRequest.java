package com.lingque.geo.subscription.dto;

import java.math.BigDecimal;
import java.util.Map;

public record SubscriptionPlanUpdateRequest(
    String name,
    String shortName,
    String description,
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
