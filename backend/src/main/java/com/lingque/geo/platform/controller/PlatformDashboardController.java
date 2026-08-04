package com.lingque.geo.platform.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.platform.dto.PlatformDashboardResponse;
import com.lingque.geo.platform.service.PlatformDashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/platform/dashboard")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class PlatformDashboardController {
    private final PlatformDashboardService dashboardService;

    public PlatformDashboardController(PlatformDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ApiResponse<PlatformDashboardResponse> getDashboard() {
        return ApiResponse.ok(dashboardService.getDashboard());
    }
}
