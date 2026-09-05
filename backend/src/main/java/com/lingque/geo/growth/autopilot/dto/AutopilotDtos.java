package com.lingque.geo.growth.autopilot.dto;

import java.util.List;

/** 运营智能体相关数据传输对象 */
public final class AutopilotDtos {

    private AutopilotDtos() {}

    public record AutopilotTaskItem(
            Long id,
            String source,
            String category,
            String priority,
            String title,
            String description,
            String actionType,
            String actionUrl,
            String status,
            Integer score,
            String createdAt,
            String executedAt,
            String resultSummary
    ) {}

    public record AutopilotScanResponse(
            int scanned,
            int created,
            int skipped
    ) {}

    public record AutopilotDashboardResponse(
            int pending,
            int confirmed,
            int executed,
            int cancelled,
            List<AutopilotTaskItem> tasks
    ) {}
}
