package com.lingque.geo.automation;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lingque.geo.automation.dto.AutomationCreateRequest;
import com.lingque.geo.automation.dto.AutomationResponse;
import com.lingque.geo.automation.dto.AutomationUpdateRequest;
import com.lingque.geo.automation.entity.AutomationRunEntity;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/automations")
public class AutomationController {

    private final AutomationService automationService;

    public AutomationController(AutomationService automationService) {
        this.automationService = automationService;
    }

    @PostMapping
    public ApiResponse<AutomationResponse> create(@Valid @RequestBody AutomationCreateRequest request) {
        return ApiResponse.ok(automationService.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<AutomationResponse> getById(@PathVariable String id) {
        return ApiResponse.ok(automationService.getById(id));
    }

    @GetMapping
    public ApiResponse<PageResponse<AutomationResponse>> page(
        @RequestParam(defaultValue = "1") long pageNo,
        @RequestParam(defaultValue = "10") long pageSize,
        @RequestParam(required = false) String status
    ) {
        return ApiResponse.ok(automationService.page(pageNo, pageSize, status));
    }

    @PutMapping("/{id}")
    public ApiResponse<AutomationResponse> update(
        @PathVariable String id,
        @Valid @RequestBody AutomationUpdateRequest request
    ) {
        return ApiResponse.ok(automationService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable String id) {
        automationService.delete(id);
        return ApiResponse.ok();
    }

    /**
     * 手动触发执行自动化任务
     */
    @PostMapping("/{id}/execute")
    public ApiResponse<AutomationRunEntity> executeNow(@PathVariable String id) {
        return ApiResponse.ok(automationService.executeNow(id));
    }

    /**
     * 启用自动化任务
     */
    @PostMapping("/{id}/enable")
    public ApiResponse<AutomationResponse> enable(@PathVariable String id) {
        return ApiResponse.ok(automationService.enable(id));
    }

    /**
     * 禁用自动化任务
     */
    @PostMapping("/{id}/disable")
    public ApiResponse<AutomationResponse> disable(@PathVariable String id) {
        return ApiResponse.ok(automationService.disable(id));
    }

    /**
     * 获取任务执行历史记录
     */
    @GetMapping("/{id}/history")
    public ApiResponse<PageResponse<AutomationRunEntity>> getExecutionHistory(
            @PathVariable String id,
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize
    ) {
        return ApiResponse.ok(automationService.getExecutionHistory(id, pageNo, pageSize));
    }
}
