package com.lingque.geo.growth.dto;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class GrowthIntelligenceDtos {

    private GrowthIntelligenceDtos() {
    }

    public record CommandCenterResponse(
            OnboardingProgress onboarding,
            TrustSummary trust,
            List<ActionItem> actions,
            List<PromptOpportunity> promptOpportunities,
            CitationIntelligence citations,
            AttributionSummary attribution,
            TechnicalAuditSummary latestTechnicalAudit,
            LocalDateTime generatedAt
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
