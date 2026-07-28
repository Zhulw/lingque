package com.lingque.geo.flywheel.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record FlywheelPipelineResponse(
    String tenantId,
    String tenantName,
    boolean isAutopilotEnabled,
    int activeStageIndex, // 1 to 7
    String overallStatus, // RUNNING, AUTOPILOT, WAITING_APPROVAL, COMPLETED
    int overallHealthScore,
    OffsetDateTime lastCycleAt,
    List<FlywheelStageItem> stages
) {
  public record FlywheelStageItem(
      int stageIndex, // 1: 监测发现, 2: 诊断分析, 3: 优化生成, 4: 发布分发, 5: 验证回溯, 6: 预警报告, 7: 回到监测
      String stageCode,
      String stageName,
      String description,
      String status, // COMPLETED, RUNNING, PENDING, READY
      String inputSummary,
      String outputSummary,
      int itemCount,
      String actionLabel,
      String targetRoute,
      OffsetDateTime updatedAt
  ) {}
}
