package com.lingque.geo.platform.dto;

import java.util.List;

public record PlatformDashboardResponse(
        Summary summary,
        List<DailyGrowth> growthTrend,
        List<TenantHealth> tenantHealth,
        List<OperationItem> actionQueue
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
            Long todayArticles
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
            String health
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
}
