package com.lingque.geo.competitor.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CompetitorBenchmarkResponse(
    Long id,
    Long tenantId,
    Long competitorId,
    String competitorName,
    String snapshotDate,
    BigDecimal visibilityScore,
    BigDecimal brandMentionRate,
    BigDecimal recommendRate,
    BigDecimal firstPlaceRate,
    Integer citationCount,
    Integer sourceCount,
    OffsetDateTime createdAt
) {}
