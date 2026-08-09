package com.lingque.geo.benchmark.controller;

import com.lingque.geo.benchmark.dto.BenchmarkDtos.BenchmarkAnalysisResponse;
import com.lingque.geo.benchmark.dto.BenchmarkDtos.BenchmarkApplyRequest;
import com.lingque.geo.benchmark.dto.BenchmarkDtos.BenchmarkApplyResponse;
import com.lingque.geo.benchmark.dto.BenchmarkDtos.BenchmarkOpportunityItem;
import com.lingque.geo.benchmark.service.ContentBenchmarkService;
import com.lingque.geo.common.api.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 内容对标改写工作台：AI 回答与文章差异对比 + 改写建议一键应用 */
@RestController
@RequestMapping("/benchmark")
public class ContentBenchmarkController {

    private final ContentBenchmarkService benchmarkService;

    public ContentBenchmarkController(ContentBenchmarkService benchmarkService) {
        this.benchmarkService = benchmarkService;
    }

    /** 对标机会列表（品牌缺席问题 + 内容覆盖情况） */
    @GetMapping("/opportunities")
    public ApiResponse<List<BenchmarkOpportunityItem>> opportunities(
            @RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(benchmarkService.opportunities(limit));
    }

    /** AI 差异分析：对比 AI 回答与现有文章，产出改写建议 */
    @PostMapping("/analyze")
    public ApiResponse<BenchmarkAnalysisResponse> analyze(
            @RequestParam String question,
            @RequestParam(required = false) Long articleId) {
        return ApiResponse.ok(benchmarkService.analyze(question, articleId));
    }

    /** 一键应用改写建议到文章 */
    @PostMapping("/apply")
    public ApiResponse<BenchmarkApplyResponse> apply(@RequestBody BenchmarkApplyRequest request) {
        return ApiResponse.ok(benchmarkService.apply(request));
    }
}
