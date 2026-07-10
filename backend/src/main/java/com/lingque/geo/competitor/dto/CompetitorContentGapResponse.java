package com.lingque.geo.competitor.dto;

import com.lingque.geo.competitor.entity.CompetitorContentGapEntity;
import java.time.LocalDateTime;

public record CompetitorContentGapResponse(
    Long id,
    Long competitorId,
    String competitorName,
    String topic,
    String gapType,
    String severity,
    String aiSuggestion,
    String relatedKeywords,
    String status,
    LocalDateTime createdAt
) {
    public static CompetitorContentGapResponse from(CompetitorContentGapEntity e, String competitorName) {
        return new CompetitorContentGapResponse(
            e.getId(), e.getCompetitorId(), competitorName,
            e.getTopic(), e.getGapType(), e.getSeverity(),
            e.getAiSuggestion(), e.getRelatedKeywords(),
            e.getStatus(), e.getCreatedAt()
        );
    }
}
