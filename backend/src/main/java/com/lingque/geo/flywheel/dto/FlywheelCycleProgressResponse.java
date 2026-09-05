package com.lingque.geo.flywheel.dto;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 飞轮周期进度统计响应。
 */
public record FlywheelCycleProgressResponse(
        int totalStages,
        int completedStages,
        int currentStage,
        double completionPercent,
        int cycleCount,
        OffsetDateTime cycleStartedAt,
        OffsetDateTime lastCompletedAt,
        List<StageProgressItem> stageProgress,
        HealthBreakdown healthBreakdown
) {
    public record StageProgressItem(
            int stageIndex,
            String stageCode,
            String stageName,
            String status,
            int itemCount,
            String inputSummary,
            String outputSummary,
            String quickAction,
            String quickActionLabel
    ) {}

    public record HealthBreakdown(
            Double monitoringScore,
            Double contentScore,
            Double visibilityScore,
            Double overallScore
    ) {}
}
