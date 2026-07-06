package com.lingque.geo.content.generation.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record ArticleMonitoringTrendResponse(
        String articleId,
        String monitoringTopic,
        List<String> targetKeywords,
        boolean hasData,
        List<TrendPoint> points,
        List<String> recommendations,
        Map<String, Object> summary
) {
    public record TrendPoint(
            String recordedAt,
            String platform,
            BigDecimal mentionRate,
            BigDecimal recommendRate,
            Integer totalMentions
    ) {
    }
}
