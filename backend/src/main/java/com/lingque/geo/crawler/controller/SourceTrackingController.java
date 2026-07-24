package com.lingque.geo.crawler.controller;

import com.lingque.geo.crawler.service.SourceTrackingService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/crawler/source-tracking")
public class SourceTrackingController {

    private final SourceTrackingService sourceTrackingService;

    public SourceTrackingController(SourceTrackingService sourceTrackingService) {
        this.sourceTrackingService = sourceTrackingService;
    }

    @GetMapping("/{taskId}/analysis")
    public SourceTrackingService.SourceAnalysisResponse analyzeSources(@PathVariable Long taskId) {
        return sourceTrackingService.analyzeSources(taskId);
    }

    @GetMapping("/trend")
    public List<SourceTrackingService.SourceTrendResponse> getSourceTrend(
            @RequestParam(defaultValue = "30") int days) {
        return sourceTrackingService.getSourceTrend(null, days);
    }
}