package com.lingque.geo.platform.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.platform.dto.PlatformTenantSubscriptionResponse;
import com.lingque.geo.platform.service.PlatformSubscriptionService;
import com.lingque.geo.subscription.dto.UsageQuotaResponse;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/platform/subscriptions")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class PlatformSubscriptionController {

    private final PlatformSubscriptionService subscriptionService;

    public PlatformSubscriptionController(PlatformSubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    /** 平台超管：租户订阅与配额总览 */
    @GetMapping
    public ApiResponse<List<PlatformTenantSubscriptionResponse>> list() {
        return ApiResponse.ok(subscriptionService.listTenantSubscriptions());
    }

    /** 平台超管：为租户指派套餐 */
    @PutMapping("/{tenantId}/plan")
    public ApiResponse<PlatformTenantSubscriptionResponse> assignPlan(
            @PathVariable Long tenantId,
            @RequestBody AssignPlanRequest request) {
        return ApiResponse.ok(subscriptionService.assignPlan(tenantId, request.planId));
    }

    /** 平台超管：调整租户配额上限 */
    @PutMapping("/{tenantId}/quotas")
    public ApiResponse<UsageQuotaResponse> adjustQuota(
            @PathVariable Long tenantId,
            @RequestBody AdjustQuotaRequest request) {
        return ApiResponse.ok(subscriptionService.adjustQuota(tenantId, request.resourceType, request.quotaLimit));
    }

    public record AssignPlanRequest(@NotNull(message = "套餐不能为空") Long planId) {}

    public record AdjustQuotaRequest(
            @NotNull(message = "资源类型不能为空") String resourceType,
            @NotNull(message = "额度上限不能为空") @PositiveOrZero(message = "额度上限不能为负") Long quotaLimit) {}
}
