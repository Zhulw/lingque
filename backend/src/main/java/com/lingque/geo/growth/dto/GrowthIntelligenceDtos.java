package com.lingque.geo.growth.dto;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class GrowthIntelligenceDtos {

    private GrowthIntelligenceDtos() {
    }

    public record CommandCenterResponse(
            RecommendationPower recommendationPower,
            OnboardingProgress onboarding,
            TrustSummary trust,
            List<ActionItem> actions,
            List<PromptOpportunity> promptOpportunities,
            CitationIntelligence citations,
            AttributionSummary attribution,
            ImpactProof impactProof,
            EvidenceTrail evidenceTrail,
            GrowthStackHealth growthStack,
            TechnicalAuditSummary latestTechnicalAudit,
            LocalDateTime generatedAt
    ) {
    }

    /**
     * 灵雀推荐力：只基于租户真实监测样本计算，没有样本时不产生虚假分数。
     */
    public record RecommendationPower(
            boolean available,
            BigDecimal score,
            String level,
            long sampleSize,
            String formulaVersion,
            List<RecommendationPowerComponent> components,
            String summary,
            LocalDateTime calculatedAt
    ) {
    }

    public record RecommendationPowerComponent(
            String key,
            String label,
            BigDecimal value,
            BigDecimal weight,
            BigDecimal contribution,
            String status,
            String explanation
    ) {
    }

    public record OnboardingProgress(
            int percent,
            int completedSteps,
            int totalSteps,
            List<OnboardingStep> steps,
            String nextAction,
            String nextActionUrl
    ) {
    }

    public record OnboardingStep(
            String key,
            String label,
            String description,
            boolean completed,
            String actionUrl
    ) {
    }

    public record TrustSummary(
            Long runId,
            String runName,
            String status,
            int answerCount,
            int successfulAnswers,
            int failedAnswers,
            int evidenceAnswers,
            BigDecimal successRate,
            BigDecimal evidenceCompleteness,
            BigDecimal crossModelAgreement,
            BigDecimal confidenceScore,
            String confidenceLevel,
            String methodologyVersion,
            List<String> methodologyNotes,
            LocalDateTime collectedAt
    ) {
    }

    public record ActionItem(
            String id,
            String category,
            String priority,
            String title,
            String reason,
            String impact,
            String actionLabel,
            String actionUrl,
            BigDecimal score
    ) {
    }

    public record PromptOpportunity(
            String question,
            String intent,
            int answerCount,
            int missingCount,
            int competitorCount,
            BigDecimal missingRate,
            BigDecimal averageVisibilityScore,
            BigDecimal opportunityScore,
            String recommendedAction
    ) {
    }

    public record CitationIntelligence(
            int totalCitations,
            int ownedCitations,
            int externalDomains,
            BigDecimal ownedShare,
            List<CitationDomain> influentialDomains,
            List<ClaimRisk> claimRisks
    ) {
    }

    public record CitationDomain(
            String domain,
            int citationCount,
            int answerCount,
            boolean owned,
            BigDecimal influenceScore,
            String recommendedAction
    ) {
    }

    public record ClaimRisk(
            Long responseId,
            String question,
            String provider,
            String summary,
            String riskType,
            String reason,
            String reportUrl
    ) {
    }

    public record AttributionSummary(
            int days,
            long aiSessions,
            long pageviews,
            long conversions,
            BigDecimal revenue,
            BigDecimal conversionRate,
            boolean referralTrackingReady,
            boolean botTrackingReady,
            List<AttributionPlatform> platforms,
            List<String> setupRecommendations
    ) {
    }

    public record AttributionPlatform(
            String code,
            long sessions,
            long conversions,
            BigDecimal revenue,
            BigDecimal conversionRate
    ) {
    }

    public record ImpactProof(
            int days,
            PeriodMetrics baseline,
            PeriodMetrics current,
            List<MetricDelta> deltas,
            BigDecimal confidenceScore,
            String confidenceLevel,
            List<String> notes
    ) {
    }

    public record PeriodMetrics(
            BigDecimal visibilityScore,
            BigDecimal mentionRate,
            BigDecimal ownedCitationRate,
            long aiSessions,
            long conversions,
            BigDecimal revenue,
            long responseSamples
    ) {
    }

    public record MetricDelta(
            String key,
            String label,
            BigDecimal baseline,
            BigDecimal current,
            BigDecimal delta,
            BigDecimal deltaPercent,
            String unit,
            String direction
    ) {
    }

    public record EvidenceTrail(
            long totalResponses,
            long traceableResponses,
            BigDecimal traceableRate,
            List<EvidenceSample> samples
    ) {
    }

    public record EvidenceSample(
            Long responseId,
            Long runId,
            String question,
            String provider,
            String model,
            boolean brandMentioned,
            BigDecimal visibilityScore,
            int sourceCount,
            String primarySource,
            String answerExcerpt,
            LocalDateTime collectedAt,
            String reportUrl
    ) {
    }

    public record GrowthExperimentRequest(
            @NotBlank(message = "实验名称不能为空") String name,
            @NotBlank(message = "实验假设不能为空") String hypothesis,
            @NotBlank(message = "目标指标不能为空") String targetMetric,
            BigDecimal targetValue,
            Integer durationDays,
            BigDecimal investmentCost,
            Long relatedArticleId
    ) {
    }

    public record GrowthExperimentItem(
            Long id,
            String name,
            String hypothesis,
            String targetMetric,
            BigDecimal targetValue,
            int durationDays,
            BigDecimal investmentCost,
            Long relatedArticleId,
            String status,
            PeriodMetrics baseline,
            PeriodMetrics result,
            BigDecimal resultLift,
            String resultSummary,
            LocalDateTime startedAt,
            LocalDateTime completedAt,
            LocalDateTime createdAt
    ) {
    }

    public record GrowthStackHealth(
            int readyCapabilities,
            int totalCapabilities,
            int percent,
            List<CapabilityStatus> capabilities
    ) {
    }

    public record CapabilityStatus(
            String key,
            String label,
            String description,
            boolean ready,
            long records,
            String actionLabel,
            String actionUrl
    ) {
    }

    public record PromptTrendItem(
            String question,
            String intent,
            long currentSamples,
            long previousSamples,
            BigDecimal sampleGrowth,
            BigDecimal currentMentionRate,
            BigDecimal previousMentionRate,
            BigDecimal mentionChange,
            BigDecimal averageVisibility,
            int providerCount,
            BigDecimal opportunityScore,
            String trend,
            String recommendedAction
    ) {
    }

    public record UrlCitationItem(
            String url,
            String domain,
            boolean owned,
            long currentCitations,
            long previousCitations,
            long citationDelta,
            BigDecimal citationGrowth,
            int answerCount,
            int providerCount,
            long botVisits,
            long aiSessions,
            long conversions,
            BigDecimal revenue,
            List<String> questions,
            List<String> providers,
            String status,
            String recommendedAction
    ) {
    }

    public record CitationPredictionRequest(
            Long articleId,
            String title,
            String summary,
            String content,
            Boolean hasSchema,
            List<String> keywords
    ) {
    }

    public record CitationPredictionResponse(
            int score,
            BigDecimal estimatedCitationProbability,
            String level,
            String methodology,
            List<PredictionCheck> checks,
            List<String> recommendations,
            List<String> matchedPrompts
    ) {
    }

    public record PredictionCheck(
            String key,
            String label,
            boolean passed,
            int score,
            int maxScore,
            String evidence,
            String recommendation
    ) {
    }

    public record AgentDeliveryStatus(
            Long tenantId,
            long publishedArticles,
            String llmsTxtUrl,
            String manifestUrl,
            List<AgentDeliveryArticle> articles
    ) {
    }

    public record AgentDeliveryArticle(
            Long id,
            String title,
            String canonicalUrl,
            String htmlUrl,
            String markdownUrl,
            LocalDateTime updatedAt
    ) {
    }

    public record TechnicalAuditRequest(
            @NotBlank(message = "URL 不能为空") String url
    ) {
    }

    public record TechnicalAuditResponse(
            Long id,
            String url,
            String finalUrl,
            int score,
            String level,
            int httpStatus,
            long responseTimeMs,
            List<TechnicalAuditCheck> checks,
            List<String> priorityFixes,
            LocalDateTime auditedAt
    ) {
    }

    public record TechnicalAuditCheck(
            String key,
            String label,
            String status,
            int weight,
            String evidence,
            String recommendation
    ) {
    }

    public record TechnicalAuditSummary(
            Long id,
            String url,
            int score,
            String level,
            LocalDateTime auditedAt
    ) {
    }
}
