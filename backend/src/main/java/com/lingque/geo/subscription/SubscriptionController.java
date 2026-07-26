package com.lingque.geo.subscription;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.subscription.dto.*;
import com.lingque.geo.subscription.service.SubscriptionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/subscription")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    public SubscriptionController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @GetMapping("/plans")
    public ApiResponse<List<SubscriptionPlanResponse>> getAllPlans() {
        return ApiResponse.ok(subscriptionService.getAllPlans());
    }

    @GetMapping("/plans/{id}")
    public ApiResponse<SubscriptionPlanResponse> getPlanById(@PathVariable String id) {
        return ApiResponse.ok(subscriptionService.getPlanById(id));
    }

    @PostMapping("/plans")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ApiResponse<SubscriptionPlanResponse> createPlan(@Valid @RequestBody SubscriptionPlanCreateRequest request) {
        return ApiResponse.ok(subscriptionService.createPlan(request));
    }

    @PutMapping("/plans/{id}")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ApiResponse<SubscriptionPlanResponse> updatePlan(
        @PathVariable String id,
        @Valid @RequestBody SubscriptionPlanUpdateRequest request) {
        return ApiResponse.ok(subscriptionService.updatePlan(id, request));
    }

    @DeleteMapping("/plans/{id}")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ApiResponse<Void> deletePlan(@PathVariable String id) {
        subscriptionService.deletePlan(id);
        return ApiResponse.ok();
    }

    @GetMapping("/tenant")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ApiResponse<TenantSubscriptionResponse> getTenantSubscription() {
        return ApiResponse.ok(subscriptionService.getTenantSubscription());
    }

    @GetMapping("/tenant/usage-quotas")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ApiResponse<List<UsageQuotaResponse>> getTenantUsageQuotas() {
        return ApiResponse.ok(subscriptionService.getTenantUsageQuotas());
    }

    @PostMapping("/tenant/upgrade")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ApiResponse<TenantSubscriptionResponse> upgradeSubscription(@Valid @RequestBody SubscriptionUpgradeRequest request) {
        return ApiResponse.ok(subscriptionService.upgradeSubscription(request.targetPlanId()));
    }
}
