package com.lingque.geo.content.generation.geo.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.content.generation.geo.dto.GeoWorkbenchDtos.GeoCitationSimulationResult;
import com.lingque.geo.content.generation.geo.dto.GeoWorkbenchDtos.GeoEnhanceRequest;
import com.lingque.geo.content.generation.geo.dto.GeoWorkbenchDtos.GeoEnhancementResult;
import com.lingque.geo.content.generation.geo.dto.GeoWorkbenchDtos.GeoEvaluateRequest;
import com.lingque.geo.content.generation.geo.dto.GeoWorkbenchDtos.GeoEvaluationResult;
import com.lingque.geo.content.generation.geo.dto.GeoWorkbenchDtos.GeoSimulateCitationRequest;
import com.lingque.geo.content.generation.geo.service.GeoWorkbenchService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GEO 竞争力工作台控制器。
 *
 * <p>引用分诊断 / 多模型引用模拟 / 结构化组件增强注入。
 */
@RestController
@RequestMapping("/content/geo")
public class GeoWorkbenchController {

    private final GeoWorkbenchService geoWorkbenchService;

    public GeoWorkbenchController(GeoWorkbenchService geoWorkbenchService) {
        this.geoWorkbenchService = geoWorkbenchService;
    }

    /** 引用分诊断 */
    @PostMapping("/evaluate")
    public ApiResponse<GeoEvaluationResult> evaluate(@RequestBody GeoEvaluateRequest request) {
        return new ApiResponse<>(0, "success", geoWorkbenchService.evaluate(request));
    }

    /** 多模型引用模拟 */
    @PostMapping("/simulate-citation")
    public ApiResponse<GeoCitationSimulationResult> simulateCitation(@RequestBody GeoSimulateCitationRequest request) {
        return new ApiResponse<>(0, "success", geoWorkbenchService.simulateCitation(request));
    }

    /** 结构化组件增强注入 */
    @PostMapping("/enhance")
    public ApiResponse<GeoEnhancementResult> enhance(@RequestBody GeoEnhanceRequest request) {
        return new ApiResponse<>(0, "success", geoWorkbenchService.enhance(request));
    }
}
