package com.lingque.geo.competitor.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.competitor.dto.*;
import com.lingque.geo.competitor.service.CompetitorIntelligenceService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/competitor")
public class CompetitorIntelligenceController {

    private final CompetitorIntelligenceService service;

    public CompetitorIntelligenceController(CompetitorIntelligenceService service) {
        this.service = service;
    }

    @GetMapping("/profiles")
    public ApiResponse<List<CompetitorProfileResponse>> listProfiles() {
        return ApiResponse.ok(service.listProfiles());
    }

    @PostMapping("/profiles")
    public ApiResponse<CompetitorProfileResponse> createProfile(@Valid @RequestBody CompetitorProfileCreateRequest request) {
        return ApiResponse.ok(service.createProfile(request));
    }

    @DeleteMapping("/profiles/{id}")
    public ApiResponse<Void> deleteProfile(@PathVariable Long id) {
        service.deleteProfile(id);
        return ApiResponse.ok();
    }

    @GetMapping("/benchmarks")
    public ApiResponse<List<CompetitorBenchmarkResponse>> listBenchmarks(
            @RequestParam(required = false) Long competitorId,
            @RequestParam(defaultValue = "30") int days) {
        return ApiResponse.ok(service.listBenchmarks(competitorId, days));
    }

    @GetMapping("/content-gaps")
    public ApiResponse<List<CompetitorContentGapResponse>> listContentGaps(
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(service.listContentGaps(status));
    }

    @PostMapping("/analyze")
    public ApiResponse<List<CompetitorContentGapResponse>> analyzeGap(@RequestParam Long competitorId) {
        return ApiResponse.ok(service.analyzeGap(competitorId));
    }

    /**
     * 更新内容差距处理状态（OPEN/IN_PROGRESS/CONTENT_GENERATED/DONE/IGNORED）
     */
    @PutMapping("/content-gaps/{id}/status")
    public ApiResponse<CompetitorContentGapResponse> updateGapStatus(
            @PathVariable Long id,
            @RequestParam String status) {
        return ApiResponse.ok(service.updateGapStatus(id, status));
    }

    @GetMapping("/overview")
    public ApiResponse<CompetitorOverviewResponse> getOverview(
            @RequestParam(defaultValue = "30") int days) {
        return ApiResponse.ok(service.getOverview(days));
    }

    @GetMapping("/share-of-voice")
    public ApiResponse<ShareOfVoiceResponse> getShareOfVoice() {
        return ApiResponse.ok(service.getShareOfVoice());
    }

    @GetMapping("/comparison")
    public ApiResponse<List<CompetitorComparisonItem>> getComparison() {
        return ApiResponse.ok(service.getComparison());
    }

    @GetMapping("/trends")
    public ApiResponse<CompetitorTrendResponse> getTrends(
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(defaultValue = "visibility_score") String metric) {
        return ApiResponse.ok(service.getTrends(days, metric));
    }
}
