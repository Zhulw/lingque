package com.lingque.geo.crawler.dto;

import java.time.OffsetDateTime;

public record CrawlerResultResponse(
    Long id,
    Long taskId,
    String provider,
    String model,
    String question,
    String answer,
    Boolean brandMentioned,
    Integer mentionCount,
    Integer rankPosition,
    Integer answerLength,
    Long durationMs,
    String status,
    String errorMessage,
    OffsetDateTime createdAt,
    String sentimentType,
    Boolean isCoreRecommendation,
    String sourceUrls
) {
}
