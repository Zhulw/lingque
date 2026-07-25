package com.lingque.geo.competitor.dto;

import java.math.BigDecimal;

public record CompetitorComparisonItem(
    Long competitorId,
    String name,
    BigDecimal visibilityScore,
    BigDecimal mentionRate,
    BigDecimal recommendRate,
    BigDecimal firstPlaceRate,
    int citationCount,
    int sourceCount,
    int gapCount,
    BigDecimal keywordOverlapRate,
    BigDecimal overallScore
) {}
