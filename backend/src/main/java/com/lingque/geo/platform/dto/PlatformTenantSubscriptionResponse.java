package com.lingque.geo.platform.dto;

import com.lingque.geo.subscription.dto.UsageQuotaResponse;
import java.util.List;

/**
 * 平台侧租户订阅与配额视图，供超管查看/调整各租户套餐与额度。
 */
public record PlatformTenantSubscriptionResponse(
        Long tenantId,
        String tenantName,
        String tenantStatus,
        Long planId,
        String planName,
        String planShortName,
        String subscriptionStatus,
        String subscriptionStartDate,
        String subscriptionEndDate,
        List<UsageQuotaResponse> quotas
) {
}
