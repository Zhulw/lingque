package com.lingque.geo.brandtruth.dto;

import java.math.BigDecimal;
import java.util.List;

public final class BrandTruthDtos {

    private BrandTruthDtos() {
    }

    public record Summary(
            boolean available,
            BigDecimal truthHealthScore,
            String level,
            long totalClaims,
            long verifiedClaims,
            long pendingClaims,
            long overdueClaims,
            long evidenceBackedClaims,
            long criticalRiskClaims,
            long conflictingClaims,
            String protocolVersion,
            List<ScoreComponent> components,
            String summary
    ) {
    }

    public record ScoreComponent(
            String key,
            String label,
            BigDecimal value,
            BigDecimal weight,
            BigDecimal contribution,
            String explanation
    ) {
    }

    public record Claim(
            String id,
            String category,
            String title,
            String content,
            String sourceName,
            String sourceUrl,
            BigDecimal confidenceScore,
            String knowledgeStatus,
            String governanceStatus,
            String riskLevel,
            String marketScope,
            String locale,
            String ownerUserId,
            String ownerName,
            String verifiedBy,
            String verifierName,
            String verifiedAt,
            String reviewDueAt,
            long evidenceCount,
            long citationCount,
            boolean conflict,
            String updatedAt
    ) {
    }

    public record ReviewRequest(
            String note,
            Integer validDays,
            String riskLevel,
            String marketScope,
            String locale
    ) {
    }

    public record ReviewRecord(
            String id,
            String action,
            String fromStatus,
            String toStatus,
            String note,
            String operatorName,
            String createdAt
    ) {
    }
}
