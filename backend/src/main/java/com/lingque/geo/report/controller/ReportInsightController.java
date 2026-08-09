package com.lingque.geo.report.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.report.dto.ReportInsightDtos.DigestPreviewResponse;
import com.lingque.geo.report.dto.ReportInsightDtos.SentimentOverviewResponse;
import com.lingque.geo.report.service.BrandSentimentService;
import com.lingque.geo.report.service.ReportDigestService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 报告洞察：品牌情绪分析 + 每周摘要预览 */
@RestController
@RequestMapping("/report/insights")
public class ReportInsightController {

    private final BrandSentimentService sentimentService;
    private final ReportDigestService digestService;

    public ReportInsightController(BrandSentimentService sentimentService,
                                   ReportDigestService digestService) {
        this.sentimentService = sentimentService;
        this.digestService = digestService;
    }

    /** 品牌情绪总览；runId 为空时取最近一次已完成的检测任务 */
    @GetMapping("/sentiment")
    public ApiResponse<SentimentOverviewResponse> sentiment(@RequestParam(required = false) Long runId) {
        return ApiResponse.ok(sentimentService.overview(runId));
    }

    /** 触发品牌情绪分析（指定任务或最近一次已完成任务） */
    @PostMapping("/sentiment/analyze")
    public ApiResponse<SentimentOverviewResponse> analyze(@RequestParam(required = false) Long runId) {
        return ApiResponse.ok(sentimentService.analyze(runId));
    }

    /** 每周摘要预览（近 7 天） */
    @GetMapping("/digest/preview")
    public ApiResponse<DigestPreviewResponse> digestPreview() {
        return ApiResponse.ok(digestService.preview());
    }
}
