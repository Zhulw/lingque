package com.lingque.geo.visibility.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record VisibilityTrendResponse(
        List<TrendPoint> points,
        BigDecimal visibilityDelta,
        BigDecimal ownedCitationShareDelta,
        Integer domainDelta
) {
    public record TrendPoint(
            Long runId,
            String runName,
            LocalDateTime completedAt,
            BigDecimal visibilityScore,
            Integer totalCitations,
            Integer ownedCitations,
            BigDecimal ownedCitationShare,
            BigDecimal citedAnswerRate,
            Integer uniqueDomains
    ) {}
}
