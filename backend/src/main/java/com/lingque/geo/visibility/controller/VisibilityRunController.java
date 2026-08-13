package com.lingque.geo.visibility.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.visibility.dto.VisibilityKeywordRankingResponse;
import com.lingque.geo.visibility.dto.VisibilityRunCreateRequest;
import com.lingque.geo.visibility.dto.VisibilityRunReportResponse;
import com.lingque.geo.visibility.dto.VisibilityRunResponse;
import com.lingque.geo.visibility.dto.VisibilityTrendResponse;
import com.lingque.geo.visibility.service.VisibilityKeywordRankingService;
import com.lingque.geo.visibility.service.VisibilityReportService;
import com.lingque.geo.visibility.service.VisibilityRunService;
import com.lingque.geo.visibility.service.VisibilityTrendService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/visibility/runs")
public class VisibilityRunController {

    private final VisibilityRunService runService;
    private final VisibilityReportService reportService;
    private final VisibilityTrendService trendService;
    private final VisibilityKeywordRankingService keywordRankingService;

    public VisibilityRunController(
            VisibilityRunService runService,
            VisibilityReportService reportService,
            VisibilityTrendService trendService,
            VisibilityKeywordRankingService keywordRankingService
    ) {
        this.runService = runService;
        this.reportService = reportService;
        this.trendService = trendService;
        this.keywordRankingService = keywordRankingService;
    }

    @PostMapping
    public ApiResponse<VisibilityRunResponse> create(@Valid @RequestBody VisibilityRunCreateRequest request) {
        return ApiResponse.ok(runService.createRun(request));
    }

    @GetMapping
    public ApiResponse<Page<VisibilityRunResponse>> page(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String status
    ) {
        return ApiResponse.ok(runService.pageRuns(pageNo, pageSize, status));
    }

    @GetMapping("/trend")
    public ApiResponse<VisibilityTrendResponse> trend(
            @RequestParam(defaultValue = "12") int limit
    ) {
        return ApiResponse.ok(trendService.getTrend(limit));
    }

    @GetMapping("/keyword-ranking")
    public ApiResponse<VisibilityKeywordRankingResponse> keywordRanking(
            @RequestParam(defaultValue = "20") int limit
    ) {
        return ApiResponse.ok(keywordRankingService.getKeywordRanking(limit));
    }

    @PostMapping("/{id}/start")
    public ApiResponse<VisibilityRunResponse> start(@PathVariable Long id) {
        return ApiResponse.ok(runService.startRun(id));
    }

    @GetMapping("/{id}/report")
    public ApiResponse<VisibilityRunReportResponse> report(@PathVariable Long id) {
        return ApiResponse.ok(reportService.getReport(id));
    }

    @GetMapping("/{id:\\d+}")
    public ApiResponse<VisibilityRunResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(runService.getRun(id));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        runService.deleteRun(id);
        return ApiResponse.ok(null);
    }
}
