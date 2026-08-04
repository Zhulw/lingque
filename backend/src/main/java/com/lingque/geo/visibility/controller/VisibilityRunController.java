package com.lingque.geo.visibility.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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
        return ApiResponse.success(runService.createRun(request));
    }

    @GetMapping
    public ApiResponse<Page<VisibilityRunResponse>> page(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String status
    ) {
        return ApiResponse.success(runService.pageRuns(pageNo, pageSize, status));
    }

    @GetMapping("/trend")
    public ApiResponse<VisibilityTrendResponse> trend(
            @RequestParam(defaultValue = "12") int limit
    ) {
        return ApiResponse.success(trendService.getTrend(limit));
    }

    @GetMapping("/keyword-ranking")
    public ApiResponse<VisibilityKeywordRankingResponse> keywordRanking(
            @RequestParam(defaultValue = "20") int limit
    ) {
        return ApiResponse.success(keywordRankingService.getKeywordRanking(limit));
    }

    @PostMapping("/{id}/start")
    public ApiResponse<VisibilityRunResponse> start(@PathVariable Long id) {
        return ApiResponse.success(runService.startRun(id));
    }

    @GetMapping("/{id}/report")
    public ApiResponse<VisibilityRunReportResponse> report(@PathVariable Long id) {
        return ApiResponse.success(reportService.getReport(id));
    }

    @GetMapping("/{id:\\d+}")
    public ApiResponse<VisibilityRunResponse> get(@PathVariable Long id) {
        return ApiResponse.success(runService.getRun(id));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        runService.deleteRun(id);
        return ApiResponse.success(null);
    }

    public record ApiResponse<T>(int code, String message, T data) {
        public static <T> ApiResponse<T> success(T data) {
            return new ApiResponse<>(0, "success", data);
        }
    }
}
