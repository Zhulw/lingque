package com.lingque.geo.recheck.dto;

import java.math.BigDecimal;

public record ArticleRecheckRunResponse(
        String runId,
        String articleId,
        String publishRecordId,
        String runName,
        String status,
        String providerScope,
        Integer questionCount,
        BigDecimal overallScore,
        BigDecimal brandMentionRate,
        BigDecimal brandAccuracyScore,
        BigDecimal questionCoverageScore,
        BigDecimal geoCitationScore,
        BigDecimal riskScore,
        String startedAt,
        String finishedAt,
        String errorMessage,
        String createdAt
) {
}
