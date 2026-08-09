package com.lingque.geo.onboarding.controller;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.onboarding.service.OnboardingService;
import com.lingque.geo.onboarding.service.OnboardingService.OnboardingOverview;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 新用户上手引导接口。
 */
@RestController
@RequestMapping("/onboarding")
public class OnboardingController {

    private final OnboardingService onboardingService;
    private final TenantGuard tenantGuard;

    public OnboardingController(OnboardingService onboardingService, TenantGuard tenantGuard) {
        this.onboardingService = onboardingService;
        this.tenantGuard = tenantGuard;
    }

    @GetMapping("/steps")
    public ApiResponse<OnboardingOverview> getSteps() {
        Long tenantId = tenantGuard.requireTenantId();
        return ApiResponse.ok(onboardingService.getOverview(tenantId));
    }
}
