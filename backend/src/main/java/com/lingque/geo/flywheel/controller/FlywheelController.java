package com.lingque.geo.flywheel.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.flywheel.dto.FlywheelAdvanceRequest;
import com.lingque.geo.flywheel.dto.FlywheelAutopilotRequest;
import com.lingque.geo.flywheel.dto.FlywheelCycleProgressResponse;
import com.lingque.geo.flywheel.dto.FlywheelPipelineResponse;
import com.lingque.geo.flywheel.dto.FlywheelStageConfigResponse;
import com.lingque.geo.flywheel.service.FlywheelService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/flywheel")
public class FlywheelController {

    private final FlywheelService flywheelService;

    public FlywheelController(FlywheelService flywheelService) {
        this.flywheelService = flywheelService;
    }

    @GetMapping("/pipeline")
    public ApiResponse<FlywheelPipelineResponse> getPipelineStatus() {
        return ApiResponse.ok(flywheelService.getPipelineStatus());
    }

    @GetMapping("/cycle-progress")
    public ApiResponse<FlywheelCycleProgressResponse> getCycleProgress() {
        return ApiResponse.ok(flywheelService.getCycleProgress());
    }

    @GetMapping("/stage-config")
    public ApiResponse<FlywheelStageConfigResponse> getStageConfig() {
        return ApiResponse.ok(FlywheelStageConfigResponse.defaultConfig());
    }

    @PostMapping("/advance")
    public ApiResponse<String> advanceStage(@RequestBody FlywheelAdvanceRequest request) {
        return ApiResponse.ok(flywheelService.advanceStage(request));
    }

    @PostMapping("/autopilot")
    public ApiResponse<Boolean> toggleAutopilot(@RequestBody FlywheelAutopilotRequest request) {
        return ApiResponse.ok(flywheelService.toggleAutopilot(request));
    }

    @PostMapping("/complete-cycle")
    public ApiResponse<String> completeCycle() {
        return ApiResponse.ok(flywheelService.completeCycle());
    }
}
