package com.lingque.geo.api.controller;

import com.lingque.geo.api.service.ApiKeyService;
import com.lingque.geo.health.service.GeoHealthScoreService;
import com.lingque.geo.shopping.service.AiShoppingTrackingService;
import com.lingque.geo.visibility.dto.VisibilityRunReportResponse;
import com.lingque.geo.visibility.service.VisibilityReportService;
import com.lingque.geo.visibility.service.VisibilityRunService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class PublicApiController {

    private final ApiKeyService apiKeyService;
    private final VisibilityRunService visibilityRunService;
    private final VisibilityReportService visibilityReportService;
    private final GeoHealthScoreService healthScoreService;
    private final AiShoppingTrackingService shoppingTrackingService;

    public PublicApiController(ApiKeyService apiKeyService,
                               VisibilityRunService visibilityRunService,
                               VisibilityReportService visibilityReportService,
                               GeoHealthScoreService healthScoreService,
                               AiShoppingTrackingService shoppingTrackingService) {
        this.apiKeyService = apiKeyService;
        this.visibilityRunService = visibilityRunService;
        this.visibilityReportService = visibilityReportService;
        this.healthScoreService = healthScoreService;
        this.shoppingTrackingService = shoppingTrackingService;
    }

    @GetMapping("/health/score")
    public ResponseEntity<?> getHealthScore(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestHeader("X-API-Secret") String secret) {

        if (!apiKeyService.validateApiKey(apiKey, secret)) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid API credentials"));
        }

        Long tenantId = apiKeyService.getTenantIdByApiKey(apiKey);
        try {
            var score = healthScoreService.getLatestScore();
            return ResponseEntity.ok(score);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/visibility/runs")
    public ResponseEntity<?> getVisibilityRuns(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestHeader("X-API-Secret") String secret,
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "10") int pageSize) {

        if (!apiKeyService.validateApiKey(apiKey, secret)) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid API credentials"));
        }

        try {
            var runs = visibilityRunService.pageRuns(pageNo, pageSize, null);
            return ResponseEntity.ok(runs);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/visibility/runs/{id}/report")
    public ResponseEntity<?> getVisibilityReport(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestHeader("X-API-Secret") String secret,
            @PathVariable Long id) {

        if (!apiKeyService.validateApiKey(apiKey, secret)) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid API credentials"));
        }

        try {
            VisibilityRunReportResponse report = visibilityReportService.getReport(id);
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/shopping/insights")
    public ResponseEntity<?> getShoppingInsights(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestHeader("X-API-Secret") String secret) {

        if (!apiKeyService.validateApiKey(apiKey, secret)) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid API credentials"));
        }

        try {
            var insights = shoppingTrackingService.getShoppingInsights();
            return ResponseEntity.ok(insights);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/shopping/history")
    public ResponseEntity<?> getShoppingHistory(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestHeader("X-API-Secret") String secret,
            @RequestParam(required = false) String platform,
            @RequestParam(defaultValue = "20") int limit) {

        if (!apiKeyService.validateApiKey(apiKey, secret)) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid API credentials"));
        }

        try {
            List<AiShoppingTrackingService.TrackingHistoryResponse> history = shoppingTrackingService.getTrackingHistory(platform, limit);
            return ResponseEntity.ok(history);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/shopping/track")
    public ResponseEntity<?> trackShopping(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestHeader("X-API-Secret") String secret,
            @RequestBody AiShoppingTrackingService.TrackingRequest request) {

        if (!apiKeyService.validateApiKey(apiKey, secret)) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid API credentials"));
        }

        try {
            var result = shoppingTrackingService.trackShoppingSearch(request);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }
}