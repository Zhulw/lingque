package com.lingque.geo.subscription.dto;

import com.lingque.geo.subscription.entity.SubscriptionPlanEntity;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record SubscriptionPlanResponse(
    Long id,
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
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
    public static SubscriptionPlanResponse from(SubscriptionPlanEntity entity) {
        return new SubscriptionPlanResponse(
            entity.id,
            entity.name,
            entity.shortName,
            entity.description,
            entity.price,
            entity.billingCycle,
            entity.status,
            entity.aiVisibilityCheckQuota,
            entity.articleGenerateQuota,
            entity.crawlerTaskQuota,
            entity.eeatAssessmentQuota,
            entity.contentOptimizerQuota,
            entity.brandKnowledgeAssetQuota,
            entity.mediaStorageQuotaMb,
            entity.maxUsers,
            entity.apiRequestQuota,
            entity.priority,
            entity.features,
            entity.createdAt,
            entity.updatedAt
        );
    }
}
