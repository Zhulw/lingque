package com.lingque.geo.monitoring.plan.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.monitoring.plan.dto.MonitoringPlanDtos.MarketSettingResponse;
import com.lingque.geo.monitoring.plan.dto.MonitoringPlanDtos.MarketSettingUpdateRequest;
import com.lingque.geo.monitoring.plan.dto.MonitoringPlanDtos.MonitoringPlanCreateRequest;
import com.lingque.geo.monitoring.plan.dto.MonitoringPlanDtos.MonitoringPlanResponse;
import com.lingque.geo.monitoring.plan.dto.MonitoringPlanDtos.MonitoringPlanUpdateRequest;
import com.lingque.geo.monitoring.plan.service.MonitoringPlanService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 监测计划与市场设置：租户作用域的定时可见度监测计划管理与市场上下文配置 */
@RestController
@RequestMapping("/monitoring")
public class MonitoringPlanController {

    private final MonitoringPlanService monitoringPlanService;

    public MonitoringPlanController(MonitoringPlanService monitoringPlanService) {
        this.monitoringPlanService = monitoringPlanService;
    }

    @GetMapping("/plans")
    public ApiResponse<List<MonitoringPlanResponse>> listPlans() {
        return ApiResponse.ok(monitoringPlanService.listPlans());
    }

    @GetMapping("/plans/{id:\\d+}")
    public ApiResponse<MonitoringPlanResponse> getPlan(@PathVariable Long id) {
        return ApiResponse.ok(monitoringPlanService.getPlan(id));
    }

    @PostMapping("/plans")
    public ApiResponse<MonitoringPlanResponse> createPlan(
            @Valid @RequestBody MonitoringPlanCreateRequest request) {
        return ApiResponse.ok(monitoringPlanService.createPlan(request));
    }

    @PutMapping("/plans/{id:\\d+}")
    public ApiResponse<MonitoringPlanResponse> updatePlan(
            @PathVariable Long id,
            @Valid @RequestBody MonitoringPlanUpdateRequest request) {
        return ApiResponse.ok(monitoringPlanService.updatePlan(id, request));
    }

    @DeleteMapping("/plans/{id:\\d+}")
    public ApiResponse<Void> deletePlan(@PathVariable Long id) {
        monitoringPlanService.deletePlan(id);
        return ApiResponse.ok();
    }

    /** 立即执行一次监测 */
    @PostMapping("/plans/{id:\\d+}/run")
    public ApiResponse<MonitoringPlanResponse> runPlan(@PathVariable Long id) {
        return ApiResponse.ok(monitoringPlanService.executeNow(id));
    }

    @GetMapping("/market-setting")
    public ApiResponse<MarketSettingResponse> getMarketSetting() {
        return ApiResponse.ok(monitoringPlanService.getMarketSetting());
    }

    @PutMapping("/market-setting")
    public ApiResponse<MarketSettingResponse> updateMarketSetting(
            @Valid @RequestBody MarketSettingUpdateRequest request) {
        return ApiResponse.ok(monitoringPlanService.updateMarketSetting(request));
    }
}
