package com.lingque.geo.visibility;

import java.util.List;

/**
 * AI 可见度任务状态的唯一口径。
 *
 * <p>visibility_run 表从创建之初即使用小写状态。集中定义可避免业务模块
 * 混用 completed/COMPLETED，导致已完成任务无法被首页、竞品分析或建议模块读取。
 */
public final class VisibilityRunStatus {

    public static final String PENDING = "pending";
    public static final String RUNNING = "running";
    public static final String COMPLETED = "completed";
    public static final String PARTIAL_FAILED = "partial_failed";
    public static final String FAILED = "failed";
    public static final String CANCELLED = "cancelled";

    private VisibilityRunStatus() {
    }

    public static List<String> reportableStatuses() {
        return List.of(COMPLETED, PARTIAL_FAILED);
    }
}
