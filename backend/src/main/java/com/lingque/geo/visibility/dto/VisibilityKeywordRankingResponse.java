package com.lingque.geo.visibility.dto;

import java.math.BigDecimal;
import java.util.List;

/** 关键词（问题）维度排名追踪结果 */
public record VisibilityKeywordRankingResponse(List<KeywordRankingItem> items) {

    public record KeywordRankingItem(
            String question,
            String latestRunName,
            String latestRunAt,
            int answeredCount,
            int brandMentionCount,
            BigDecimal mentionRate,
            BigDecimal recommendRate,
            BigDecimal avgRankPosition,
            BigDecimal visibilityScore,
            String deltaDirection,
            BigDecimal mentionRateDelta
    ) {
    }
}
