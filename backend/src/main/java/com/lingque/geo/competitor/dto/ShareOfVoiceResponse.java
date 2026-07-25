package com.lingque.geo.competitor.dto;

import java.math.BigDecimal;
import java.util.List;

public record ShareOfVoiceResponse(
    String brandName,
    BigDecimal brandShare,
    List<CompetitorShare> competitors,
    List<ProviderBreakdown> providerBreakdown
) {
    public record CompetitorShare(
        Long competitorId,
        String name,
        BigDecimal sharePercentage,
        long mentionCount
    ) {}

    public record ProviderBreakdown(
        String provider,
        BigDecimal brandShare,
        List<CompetitorShareItem> competitors
    ) {}

    public record CompetitorShareItem(
        Long competitorId,
        String name,
        BigDecimal sharePercentage
    ) {}
}
