package com.lingque.geo.subscription.dto;

import com.lingque.geo.subscription.entity.UsageQuotaEntity;
import java.time.OffsetDateTime;

public record UsageQuotaResponse(
    Long id,
    Long tenantId,
    String resourceType,
    String resourceName,
    Long used,
    Long limit,
    Long remaining,
    Double percentage,
    String resetPeriod,
    OffsetDateTime lastResetAt,
    OffsetDateTime nextResetAt,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt,
    /** 按当前消耗速率估算的剩余可用天数；无法估算时为 null */
    Long projectedExhaustDays,
    /** 已触发的最高预警等级（70/85/95）；未触发时为 null */
    Integer warningLevelReached
) {
    public static UsageQuotaResponse from(UsageQuotaEntity entity) {
        return from(entity, null, null);
    }

    public static UsageQuotaResponse from(UsageQuotaEntity entity, Long projectedExhaustDays, Integer warningLevelReached) {
        long remaining = entity.quotaLimit - entity.used;
        double percentage = entity.quotaLimit > 0 ? (double) entity.used / entity.quotaLimit * 100 : 0;
        return new UsageQuotaResponse(
            entity.id,
            entity.tenantId,
            entity.resourceType,
            getResourceTypeName(entity.resourceType),
            entity.used,
            entity.quotaLimit,
            remaining,
            percentage,
            entity.resetPeriod,
            entity.lastResetAt,
            entity.nextResetAt,
            entity.createdAt,
            entity.updatedAt,
            projectedExhaustDays,
            warningLevelReached
        );
    }

    private static String getResourceTypeName(String resourceType) {
        return switch (resourceType) {
            case "AI_VISIBILITY_CHECK" -> "AI可见度检测";
            case "ARTICLE_GENERATE" -> "文章生成";
            case "CRAWLER_TASK" -> "爬虫抓取";
            case "EEAT_ASSESSMENT" -> "E-E-A-T评分";
            case "CONTENT_OPTIMIZER" -> "内容优化";
            case "BRAND_KNOWLEDGE_ASSET" -> "品牌知识资产";
            case "MEDIA_STORAGE" -> "媒体存储空间";
            case "API_REQUEST" -> "API调用";
            default -> resourceType;
        };
    }
}
