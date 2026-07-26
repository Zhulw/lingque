package com.lingque.geo.api.controller;

import com.lingque.geo.health.service.GeoHealthScoreService;
import com.lingque.geo.shopping.service.AiShoppingTrackingService;
import com.lingque.geo.visibility.dto.VisibilityRunReportResponse;
import com.lingque.geo.visibility.service.VisibilityReportService;
import com.lingque.geo.visibility.service.VisibilityRunService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
@RestController
@RequestMapping("/api/public")
public class PublicApiController {

    private final VisibilityRunService visibilityRunService;
    private final VisibilityReportService visibilityReportService;
    private final GeoHealthScoreService healthScoreService;
    private final AiShoppingTrackingService shoppingTrackingService;

    public PublicApiController(VisibilityRunService visibilityRunService,
                               VisibilityReportService visibilityReportService,
                               GeoHealthScoreService healthScoreService,
                               AiShoppingTrackingService shoppingTrackingService) {
        this.visibilityRunService = visibilityRunService;
        this.visibilityReportService = visibilityReportService;
        this.healthScoreService = healthScoreService;
        this.shoppingTrackingService = shoppingTrackingService;
    }

    @GetMapping("/health/score")
    public ResponseEntity<?> getHealthScore() {
        return ResponseEntity.ok(healthScoreService.getLatestScore());
    }

    @GetMapping("/visibility/runs")
    public ResponseEntity<?> getVisibilityRuns(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(visibilityRunService.pageRuns(pageNo, pageSize, null));
    }

    @GetMapping("/visibility/runs/{id}/report")
    public ResponseEntity<?> getVisibilityReport(
            @PathVariable Long id) {
        VisibilityRunReportResponse report = visibilityReportService.getReport(id);
        return ResponseEntity.ok(report);
    }

    @GetMapping("/shopping/insights")
    public ResponseEntity<?> getShoppingInsights() {
        return ResponseEntity.ok(shoppingTrackingService.getShoppingInsights());
    }

    @GetMapping("/shopping/history")
    public ResponseEntity<?> getShoppingHistory(
            @RequestParam(required = false) String platform,
            @RequestParam(defaultValue = "20") int limit) {
        List<AiShoppingTrackingService.TrackingHistoryResponse> history =
            shoppingTrackingService.getTrackingHistory(platform, limit);
        return ResponseEntity.ok(history);
    }

    @PostMapping("/shopping/track")
    public ResponseEntity<?> trackShopping(
            @RequestBody AiShoppingTrackingService.TrackingRequest request) {
        return ResponseEntity.ok(shoppingTrackingService.trackShoppingSearch(request));
    }
}
