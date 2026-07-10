package com.lingque.geo.competitor.dto;

import com.lingque.geo.competitor.entity.CompetitorBenchmarkEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record CompetitorBenchmarkResponse(
    Long id,
    Long competitorId,
    LocalDate snapshotDate,
    BigDecimal visibilityScore,
    BigDecimal brandMentionRate,
    BigDecimal recommendRate,
    BigDecimal firstPlaceRate,
    Integer citationCount,
    Integer sourceCount,
    String topTopicsJson,
    LocalDateTime createdAt
) {
    public static CompetitorBenchmarkResponse from(CompetitorBenchmarkEntity e) {
        return new CompetitorBenchmarkResponse(
            e.getId(), e.getCompetitorId(), e.getSnapshotDate(),
            e.getVisibilityScore(), e.getBrandMentionRate(),
            e.getRecommendRate(), e.getFirstPlaceRate(),
            e.getCitationCount(), e.getSourceCount(),
            e.getTopTopicsJson(), e.getCreatedAt()
        );
    }
}
