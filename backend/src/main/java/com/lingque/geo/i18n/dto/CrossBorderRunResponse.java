package com.lingque.geo.i18n.dto;

import com.lingque.geo.i18n.entity.CrossBorderRunEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CrossBorderRunResponse(
    Long id,
    Long localeId,
    String locale,
    String status,
    BigDecimal visibilityScore,
    BigDecimal brandMentionRate,
    BigDecimal recommendRate,
    Integer totalQueries,
    Integer successQueries,
    String aiSuggestion,
    LocalDateTime createdAt,
    LocalDateTime completedAt
) {
    public static CrossBorderRunResponse from(CrossBorderRunEntity e) {
        return new CrossBorderRunResponse(
            e.getId(), e.getLocaleId(), e.getLocale(), e.getStatus(),
            e.getVisibilityScore(), e.getBrandMentionRate(), e.getRecommendRate(),
            e.getTotalQueries(), e.getSuccessQueries(), e.getAiSuggestion(),
            e.getCreatedAt(), e.getCompletedAt()
        );
    }
}
