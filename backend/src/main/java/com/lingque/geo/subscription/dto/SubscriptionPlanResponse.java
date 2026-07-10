package com.lingque.geo.subscription.dto;

import com.lingque.geo.subscription.entity.PlanQuotaEntity;
import com.lingque.geo.subscription.entity.SubscriptionPlanEntity;
import com.lingque.geo.subscription.enums.QuotaResourceType;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
    Map<String, Long> quotas,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
    public static SubscriptionPlanResponse from(SubscriptionPlanEntity entity) {
        return from(entity, List.of());
    }

    public static SubscriptionPlanResponse from(SubscriptionPlanEntity entity, List<PlanQuotaEntity> planQuotas) {
        Map<String, Long> quotaMap = planQuotas.stream()
            .collect(Collectors.toMap(
                pq -> pq.resourceType,
                pq -> pq.quotaLimit != null ? pq.quotaLimit : 0L,
                (a, b) -> a
            ));

        // 保持对旧字段的兼容：如果 plan_quota 没有定义，则回退到实体字段
        if (quotaMap.isEmpty()) {
            quotaMap = Map.of(
                QuotaResourceType.AI_VISIBILITY_CHECK.getCode(), defaultLong(entity.aiVisibilityCheckQuota),
                QuotaResourceType.ARTICLE_GENERATE.getCode(), defaultLong(entity.articleGenerateQuota),
                QuotaResourceType.CRAWLER_TASK.getCode(), defaultLong(entity.crawlerTaskQuota),
                QuotaResourceType.EEAT_ASSESSMENT.getCode(), defaultLong(entity.eeatAssessmentQuota),
                QuotaResourceType.CONTENT_OPTIMIZER.getCode(), defaultLong(entity.contentOptimizerQuota),
                QuotaResourceType.BRAND_KNOWLEDGE_ASSET.getCode(), defaultLong(entity.brandKnowledgeAssetQuota),
                QuotaResourceType.MEDIA_STORAGE.getCode(), defaultLong(entity.mediaStorageQuotaMb),
                QuotaResourceType.API_REQUEST.getCode(), defaultLong(entity.apiRequestQuota)
            );
        }

        return new SubscriptionPlanResponse(
            entity.id,
            entity.name,
            entity.shortName,
            entity.description,
            entity.price,
            entity.billingCycle,
            entity.status,
            quotaMap.getOrDefault(QuotaResourceType.AI_VISIBILITY_CHECK.getCode(), entity.aiVisibilityCheckQuota),
            quotaMap.getOrDefault(QuotaResourceType.ARTICLE_GENERATE.getCode(), entity.articleGenerateQuota),
            quotaMap.getOrDefault(QuotaResourceType.CRAWLER_TASK.getCode(), entity.crawlerTaskQuota),
            quotaMap.getOrDefault(QuotaResourceType.EEAT_ASSESSMENT.getCode(), entity.eeatAssessmentQuota),
            quotaMap.getOrDefault(QuotaResourceType.CONTENT_OPTIMIZER.getCode(), entity.contentOptimizerQuota),
            quotaMap.getOrDefault(QuotaResourceType.BRAND_KNOWLEDGE_ASSET.getCode(), entity.brandKnowledgeAssetQuota),
            quotaMap.getOrDefault(QuotaResourceType.MEDIA_STORAGE.getCode(), entity.mediaStorageQuotaMb),
            entity.maxUsers,
            quotaMap.getOrDefault(QuotaResourceType.API_REQUEST.getCode(), entity.apiRequestQuota),
            entity.priority,
            entity.features,
            quotaMap,
            entity.createdAt,
            entity.updatedAt
        );
    }

    private static Long defaultLong(Long value) {
        return value != null ? value : 0L;
    }
}
