package com.lingque.geo.crawler.dto;

import java.util.List;
import java.util.Map;

public final class CrawlReportDtos {

    private CrawlReportDtos() {}

    /** 完整检测报告数据 */
    public record CrawlerReportSummary(
        Long taskId,
        String taskName,
        String brandName,
        String brandDomain,
        Integer totalQuestions,
        Double geoScore,  // GEO 总分 (0-100)
        Integer nationalBrandMentionCount,  // 全国品牌提及数
        Double nationalBrandRate,  // 全国品牌出现率 (%)
        Integer localBrandMentionCount,  // 本地品牌提及数
        Double localBrandRate,  // 本地经营主体出现率 (%)
        Integer recommendedCount,  // 明确推荐数
        Double recommendRate,  // 明确推荐率 (%)
        String coreConclusion,  // 核心结论
        Map<String, CategoryScore> categoryScores,  // 六类问题得分
        List<CompetitorCount> competitorCounts,  // 竞品出现次数
        List<String> riskDiagnoses,  // 主要风险诊断
        List<OptimizationAction> optimizationActions,  // 优先优化动作
        String createdAt,  // 报告生成时间
        List<String> providerNames,  // 使用的 AI 引擎列表
        Map<String, Integer> categoryQuestionCounts  // 各分类问题数量
    ) {}

    /** 分类问题得分 */
    public record CategoryScore(
        String category,  // brand_direct/service_demand/industry_recommend/competitor_comparison/solution_consultation/risk_correction
        Double score,  // 得分 (0-5)
        String level  // 较弱/一般/较强/缺席/全缺席
    ) {}

    /** 竞品出现次数 */
    public record CompetitorCount(
        String competitorName,
        Integer count,
        String rank  // 最强对手/次要对手
    ) {}

    /** 优化动作 */
    public record OptimizationAction(
        Integer priority,  // 优先级 1-3
        String actionTitle,  // 统一真实口径/建设门店信源/抢占采购问题
        String actionDesc  // 详细描述
    ) {}
}
