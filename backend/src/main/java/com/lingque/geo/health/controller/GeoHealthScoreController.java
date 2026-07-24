package com.lingque.geo.health.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.health.service.GeoHealthScoreService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/health/score")
public class GeoHealthScoreController {

    private final GeoHealthScoreService service;

    public GeoHealthScoreController(GeoHealthScoreService service) {
        this.service = service;
    }

    @GetMapping("/latest")
    public ApiResponse<GeoHealthScoreService.GeoHealthScoreResponse> getLatestScore() {
        return ApiResponse.ok(service.getLatestScore());
    }

    @PostMapping("/evaluate")
    public ApiResponse<GeoHealthScoreService.GeoHealthScoreResponse> evaluate() {
        return ApiResponse.ok(service.evaluate());
    }

    @GetMapping("/history")
    public ApiResponse<List<GeoHealthScoreService.ScoreHistoryResponse>> getScoreHistory(
            @RequestParam(defaultValue = "30") int days) {
        return ApiResponse.ok(service.getScoreHistory(days));
    }
}