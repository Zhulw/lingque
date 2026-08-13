package com.lingque.geo.health.controller;

import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.health.service.SystemHealthService;
import com.lingque.geo.health.service.SystemHealthService.HealthSummary;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 系统健康中心：统一展示数据库、AI 引擎、任务队列、归因埋点等健康状态。
 *
 * <p>普通用户看到通俗的结果与建议；管理员额外看到错误原因与重试入口。
 */
@RestController
@RequestMapping("/health-center")
public class SystemHealthController {

    private final SystemHealthService systemHealthService;

    public SystemHealthController(SystemHealthService systemHealthService) {
        this.systemHealthService = systemHealthService;
    }

    @GetMapping("/summary")
    public ApiResponse<HealthSummary> summary() {
        boolean isAdmin = isAdmin();
        return ApiResponse.ok(systemHealthService.summary(isAdmin));
    }

    private boolean isAdmin() {
        String role = UserContext.getRole();
        if (role == null) return false;
        String normalized = role.toUpperCase().replace("-", "_");
        return normalized.contains("ADMIN");
    }
}
