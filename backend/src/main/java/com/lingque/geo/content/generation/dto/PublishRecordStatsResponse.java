package com.lingque.geo.content.generation.dto;

public record PublishRecordStatsResponse(
    long totalRecords,
    long successCount,
    long failedCount,
    double successRate,
    long todayCount,
    long thisWeekCount
) {}
