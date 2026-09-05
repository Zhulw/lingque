package com.lingque.geo.growth.autopilot.controller;

import com.lingque.geo.growth.autopilot.dto.AutopilotDtos.AutopilotDashboardResponse;
import com.lingque.geo.growth.autopilot.dto.AutopilotDtos.AutopilotScanResponse;
import com.lingque.geo.growth.autopilot.dto.AutopilotDtos.AutopilotTaskItem;
import com.lingque.geo.growth.autopilot.service.AutopilotService;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 运营智能体（GEO Autopilot）：自动扫描、任务确认/执行/取消闭环（已合并到 growth 模块下） */
@RestController
@RequestMapping("/growth/autopilot")
public class AutopilotController {

    private final AutopilotService autopilotService;

    public AutopilotController(AutopilotService autopilotService) {
        this.autopilotService = autopilotService;
    }

    /** 任务列表（分页） */
    @GetMapping("/tasks")
    public ApiResponse<PageResponse<AutopilotTaskItem>> tasks(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "20") long pageSize) {
        return ApiResponse.ok(autopilotService.list(status, category, pageNo, pageSize));
    }

    /** 仪表盘：各状态统计 + 活跃任务 */
    @GetMapping("/dashboard")
    public ApiResponse<AutopilotDashboardResponse> dashboard() {
        return ApiResponse.ok(autopilotService.dashboard());
    }

    /** 手动触发自动扫描，生成优化任务 */
    @PostMapping("/scan")
    public ApiResponse<AutopilotScanResponse> scan() {
        return ApiResponse.ok(autopilotService.scan());
    }

    /** 确认任务：pending → confirmed */
    @PostMapping("/tasks/{id}/confirm")
    public ApiResponse<AutopilotTaskItem> confirm(@PathVariable Long id) {
        return ApiResponse.ok(autopilotService.confirm(id));
    }

    /** 执行任务：confirmed/pending → executed */
    @PostMapping("/tasks/{id}/execute")
    public ApiResponse<AutopilotTaskItem> execute(@PathVariable Long id) {
        return ApiResponse.ok(autopilotService.execute(id));
    }

    /** 取消任务：pending/confirmed → cancelled */
    @PostMapping("/tasks/{id}/cancel")
    public ApiResponse<AutopilotTaskItem> cancel(@PathVariable Long id) {
        return ApiResponse.ok(autopilotService.cancel(id));
    }
}
