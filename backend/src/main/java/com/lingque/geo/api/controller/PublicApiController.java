package com.lingque.geo.api.controller;

import com.lingque.geo.health.service.GeoHealthScoreService;
import com.lingque.geo.visibility.dto.VisibilityRunReportResponse;
import com.lingque.geo.visibility.service.VisibilityReportService;
import com.lingque.geo.visibility.service.VisibilityRunService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public")
public class PublicApiController {

    private final VisibilityRunService visibilityRunService;
    private final VisibilityReportService visibilityReportService;
    private final GeoHealthScoreService healthScoreService;

    public PublicApiController(VisibilityRunService visibilityRunService,
                               VisibilityReportService visibilityReportService,
                               GeoHealthScoreService healthScoreService) {
        this.visibilityRunService = visibilityRunService;
        this.visibilityReportService = visibilityReportService;
        this.healthScoreService = healthScoreService;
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
}
