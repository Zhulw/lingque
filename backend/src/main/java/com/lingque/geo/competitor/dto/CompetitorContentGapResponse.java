package com.lingque.geo.competitor.dto;

import java.time.OffsetDateTime;

public record CompetitorContentGapResponse(
    Long id,
    Long tenantId,
    Long competitorId,
    String competitorName,
    String topic,
    String gapType,
    String severity,
    String aiSuggestion,
    String relatedKeywords,
    String status,
    OffsetDateTime createdAt
) {}
