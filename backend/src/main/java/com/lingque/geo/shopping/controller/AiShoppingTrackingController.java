package com.lingque.geo.shopping.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.shopping.service.AiShoppingTrackingService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/shopping")
public class AiShoppingTrackingController {

    private final AiShoppingTrackingService service;

    public AiShoppingTrackingController(AiShoppingTrackingService service) {
        this.service = service;
    }

    @PostMapping("/track")
    public ApiResponse<AiShoppingTrackingService.TrackingResultResponse> trackShoppingSearch(
            @RequestBody AiShoppingTrackingService.TrackingRequest request) {
        return ApiResponse.ok(service.trackShoppingSearch(request));
    }

    @GetMapping("/history")
    public ApiResponse<List<AiShoppingTrackingService.TrackingHistoryResponse>> getTrackingHistory(
            @RequestParam(required = false) String platform,
            @RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(service.getTrackingHistory(platform, limit));
    }

    @GetMapping("/insights")
    public ApiResponse<Map<String, Object>> getShoppingInsights() {
        return ApiResponse.ok(service.getShoppingInsights());
    }
}