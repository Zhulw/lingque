package com.lingque.geo.visibility.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record VisibilityRunReportResponse(
        RunOverview overview,
        List<ResponseItem> responses,
        List<CompetitorMentionItem> competitorMentions,
        List<ApiUsageItem> apiUsages,
        CitationAnalysis citations,
        List<RiskQuestionItem> riskQuestions,
        List<RecommendationItem> recommendations,
        List<BreakdownItem> regionBreakdown,
        List<BreakdownItem> modelBreakdown
) {

    public record RunOverview(
            Long id,
            String name,
            String brandName,
            String industry,
            String region,
            String status,
            Integer totalJobs,
            Integer completedJobs,
            Integer failedJobs,
            BigDecimal brandMentionRate,
            BigDecimal recommendRate,
            BigDecimal firstPlaceRate,
            BigDecimal competitorPressureRate,
            BigDecimal sourceCoverageRate,
            BigDecimal modelCoverageRate,
            BigDecimal visibilityScore,
            String topCompetitor,
            LocalDateTime createdAt,
            LocalDateTime startedAt,
            LocalDateTime completedAt
    ) {
    }

    public record ResponseItem(
            Long id,
            Long jobId,
            Long promptId,
            String provider,
            String model,
            String question,
            String answer,
            Boolean brandMentioned,
            Boolean recommended,
            Integer mentionCount,
            Integer rankPosition,
            Integer brandFirstPosition,
            BigDecimal visibilityScore,
            String summary,
            Integer answerLength,
            Long durationMs,
            String status,
            String errorMessage,
            LocalDateTime createdAt
    ) {
    }

    public record CompetitorMentionItem(
            Long id,
            Long responseId,
            String competitorName,
            Integer mentionCount,
            Integer firstPosition,
            Boolean beforeBrand,
            LocalDateTime createdAt
    ) {
    }

    public record ApiUsageItem(
            Long id,
            Long responseId,
            String provider,
            String model,
            Integer promptTokens,
            Integer completionTokens,
            Integer totalTokens,
            BigDecimal estimatedCost,
            LocalDateTime createdAt
    ) {
    }

    public record CitationAnalysis(
            Integer totalCitations,
            Integer uniqueDomains,
            Integer ownedCitations,
            BigDecimal ownedCitationRate,
            Integer responsesWithCitations,
            BigDecimal responseCitationRate,
            List<SourceDomainItem> domains,
            List<SourceUrlItem> urls,
            List<PlatformCitationItem> platforms
    ) {
    }

    public record SourceDomainItem(
            String domain,
            Integer citationCount,
            Integer responseCount,
            Boolean owned,
            BigDecimal citationShare
    ) {
    }

    public record SourceUrlItem(
            String url,
            String domain,
            Integer citationCount,
            Integer responseCount,
            Boolean owned
    ) {
    }

    public record PlatformCitationItem(
            String provider,
            Integer answerCount,
            Integer citedAnswerCount,
            Integer ownedCitedAnswerCount,
            Integer citationCount,
            BigDecimal citationRate
    ) {
    }

    public record RiskQuestionItem(
            Long responseId,
            String question,
            String provider,
            String model,
            String riskType,
            String reason,
            BigDecimal visibilityScore
    ) {
    }

    public record RecommendationItem(
            String type,
            String severity,
            String title,
            String content
    ) {
    }

    /** 分群统计项：按地区或模型角色聚合的单条结果 */
    public record BreakdownItem(
            String dimension,
            String label,
            Integer answerCount,
            Integer mentionedCount,
            Integer recommendedCount,
            Integer firstPlaceCount,
            BigDecimal mentionRate,
            BigDecimal recommendRate,
            BigDecimal avgScore
    ) {
    }
}
