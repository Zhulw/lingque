package com.lingque.geo.flywheel.dto;

import java.util.List;

/**
 * 飞轮阶段配置元数据，用于前端渲染快速操作和阶段说明。
 */
public record FlywheelStageConfigResponse(
        List<StageConfigItem> stages
) {
    public record StageConfigItem(
            int stageIndex,
            String stageCode,
            String name,
            String shortName,
            String icon,
            String color,
            String description,
            String quickActionRoute,
            List<QuickAction> quickActions,
            List<String> keyMetrics
    ) {}

    public record QuickAction(
            String action,
            String label,
            String icon,
            String route
    ) {}

    public static FlywheelStageConfigResponse defaultConfig() {
        return new FlywheelStageConfigResponse(List.of(
                new StageConfigItem(1, "MONITOR", "监测发现", "监测", "🔍", "#3b82f6",
                        "AI 引擎全网巡检，监测品牌关键词排名、竞品动态和可见度变化",
                        "/workspace/monitoring",
                        List.of(
                                new QuickAction("run_monitoring", "启动全网监测", "🔍", "/workspace/monitoring"),
                                new QuickAction("view_runs", "查看检测任务", "📋", "/workspace/monitoring/runs")
                        ),
                        List.of("品牌关键词数", "引用率变化", "可见度趋势")),
                new StageConfigItem(2, "DIAGNOSE", "诊断分析", "诊断", "📊", "#8b5cf6",
                        "分析监测数据，定位 GEO 缺口和优化机会，输出诊断报告",
                        "/workspace/optimizer",
                        List.of(
                                new QuickAction("run_optimizer", "生成优化建议", "💡", "/workspace/optimizer"),
                                new QuickAction("view_competitor", "竞品分析", "🎯", "/workspace/competitor")
                        ),
                        List.of("GEO 缺口数", "建议条数", "竞品对比")),
                new StageConfigItem(3, "GENERATE", "优化生成", "生成", "✍️", "#ec4899",
                        "基于诊断结果，AI 生成高质量 GEO 内容（文章、FAQ、Schema）",
                        "/workspace/articles",
                        List.of(
                                new QuickAction("create_article", "创建文章", "✍️", "/workspace/articles"),
                                new QuickAction("generate_schema", "生成 Schema", "📐", "/workspace/schema"),
                                new QuickAction("batch_generate", "批量生成", "📦", "/workspace/articles")
                        ),
                        List.of("文章产出数", "AI 质量分", "Schema 覆盖率")),
                new StageConfigItem(4, "PUBLISH", "发布分发", "发布", "🚀", "#f97316",
                        "将生成内容发布到多渠道，建立 AI 蜘蛛可抓取的高质量内容矩阵",
                        "/workspace/publish",
                        List.of(
                                new QuickAction("publish_now", "立即发布", "🚀", "/workspace/publish"),
                                new QuickAction("automate", "设置自动发布", "⏰", "/workspace/automations")
                        ),
                        List.of("已发布文章", "分发渠道数", "自动化率")),
                new StageConfigItem(5, "VERIFY", "验证回溯", "验证", "🧪", "#06b6d4",
                        "AI 引擎回测，验证内容被引用情况、检测排名变化",
                        "/workspace/records",
                        List.of(
                                new QuickAction("run_recheck", "执行回测", "🧪", "/workspace/records"),
                                new QuickAction("view_report", "查看回测报告", "📊", "/workspace/records")
                        ),
                        List.of("引用率变化", "排名提升数", "内容健康分")),
                new StageConfigItem(6, "REPORT", "预警报告", "报告", "🔔", "#eab308",
                        "计算全域健康分，输出决策告警和优化行动建议",
                        "/workspace/alert",
                        List.of(
                                new QuickAction("view_alerts", "查看预警", "🔔", "/workspace/alert"),
                                new QuickAction("view_health", "内容健康", "❤️", "/workspace/content-health")
                        ),
                        List.of("活跃预警数", "健康得分", "行动建议数")),
                new StageConfigItem(7, "LOOP", "回到监测", "闭环", "🔄", "#10b981",
                        "将验证成果合流回监测阵列，更新关键词库，形成永动正向飞轮",
                        "/workspace/flywheel",
                        List.of(
                                new QuickAction("update_keywords", "更新关键词库", "🔄", "/workspace/keywords"),
                                new QuickAction("restart_cycle", "启动新一轮", "▶️", "/workspace/flywheel")
                        ),
                        List.of("关键词更新", "新周期启动", "飞轮转速"))
        ));
    }
}
