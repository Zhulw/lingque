package com.lingque.geo.competitor.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CompetitorTrendResponse(
    List<TrendPoint> points,
    List<TrendSeries> series
) {
    public record TrendPoint(
        LocalDate date,
        List<MetricValue> metrics
    ) {}

    public record TrendSeries(
        Long competitorId,
        String competitorName,
        String color,
        List<MetricValue> values
    ) {}

    public record MetricValue(
        String metric,
        BigDecimal value
    ) {}
}
