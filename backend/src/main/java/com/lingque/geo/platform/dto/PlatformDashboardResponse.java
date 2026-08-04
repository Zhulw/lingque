package com.lingque.geo.platform.dto;

import java.math.BigDecimal;
import java.util.List;

public record PlatformDashboardResponse(
        Summary summary,
        List<DailyGrowth> growthTrend,
        List<TenantHealth> tenantHealth,
        List<OperationItem> actionQueue,
        List<NameValue> subscriptionDistribution,
        List<AiUsageDay> aiUsageTrend,
        List<ReviewDay> reviewTrend,
        List<VisibilityRunDay> visibilityTrend
) {
    public record Summary(
            Long totalTenants,
            Long activeTenants,
            Long totalUsers,
            Long activeUsers,
            Long activeSubscriptions,
            Long pendingCertifications,
            Long pendingArticles,
            Long failedVisibilityRuns24h,
            Long todayNewUsers,
            Long todayArticles,
            Long totalArticles,
            BigDecimal monthlyIncome,
            Long todayAiRequests,
            BigDecimal todayAiCost,
            Long todayVisibilityRuns,
            Long visibilityOkRuns24h,
            Long visibilityFailRuns24h
    ) {}

    public record DailyGrowth(
            String day,
            Long newUsers,
            Long newTenants,
            Long newArticles
    ) {}

    public record TenantHealth(
            Long tenantId,
            String tenantName,
            String tenantStatus,
            Long userCount,
            Long activeUserCount,
            Long articleCount,
            Long visibilityRunCount,
            String lastActivityAt,
            String health,
            String planName,
            String subscriptionStatus,
            String subscriptionEndDate
    ) {}

    public record OperationItem(
            String type,
            String severity,
            String title,
            String description,
            Long count,
            String actionLabel,
            String actionUrl
    ) {}

    public record NameValue(
            String name,
            Long value
    ) {}

    public record AiUsageDay(
            String day,
            Long requests,
            BigDecimal cost
    ) {}

    public record ReviewDay(
            String day,
            Long newArticles,
            Long approved,
            Long rejected
    ) {}

    public record VisibilityRunDay(
            String day,
            Long success,
            Long failed
    ) {}
}
