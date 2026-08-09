package com.lingque.geo.benchmark.dto;

import java.util.List;

/** 内容对标改写工作台相关数据传输对象 */
public final class BenchmarkDtos {

    private BenchmarkDtos() {}

    /** 对标机会：某个品牌缺席的 AI 问题 + 租户现有内容覆盖情况 */
    public record BenchmarkOpportunityItem(
            String question,
            String intent,
            int missingCount,
            int answerCount,
            String aiAnswerSample,
            Long articleId,
            String articleTitle,
            String articleStatus,
            String type,          // CONTENT_GAP: 有文章但未被引用；CONTENT_MISSING: 无覆盖文章
            String suggestion
    ) {}

    /** AI 差异分析中的单个差距点 */
    public record GapItem(
            String title,
            String detail
    ) {}

    /** AI 差异分析结果 */
    public record BenchmarkAnalysisResponse(
            String question,
            List<GapItem> gaps,
            String suggestion,
            String recommendedTitle,
            String recommendedSummary,
            List<String> keywords,
            String provider,
            boolean fallback
    ) {}

    /** 一键应用改写建议请求 */
    public record BenchmarkApplyRequest(
            Long articleId,
            String title,
            String summary,
            List<String> keywords
    ) {}

    /** 应用结果 */
    public record BenchmarkApplyResponse(
            Long articleId,
            String title,
            String summary,
            String keywords,
            String status
    ) {}
}
