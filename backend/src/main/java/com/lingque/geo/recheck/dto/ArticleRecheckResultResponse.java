package com.lingque.geo.recheck.dto;

import java.math.BigDecimal;
import java.util.List;

public record ArticleRecheckResultResponse(
        String id,
        String runId,
        String articleId,
        String questionId,
        String questionText,
        String provider,
        String model,
        String answer,
        Boolean brandMentioned,
        Boolean brandRecommended,
        BigDecimal brandAccuracyScore,
        List<String> keywordHits,
        List<String> topicHits,
        List<String> riskFlags,
        BigDecimal score,
        String summary,
        String suggestion,
        Long durationMs,
        String createdAt
) {
}
