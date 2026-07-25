package com.lingque.geo.competitor.dto;

import java.util.List;

public record CompetitorOverviewResponse(
    long totalCompetitors,
    long totalGaps,
    long highSeverityGaps,
    long mediumSeverityGaps,
    long lowSeverityGaps,
    int benchmarkDays,
    List<CompetitorProfileResponse> profiles,
    List<CompetitorBenchmarkResponse> latestBenchmarks,
    List<CompetitorContentGapResponse> recentGaps
) {}
