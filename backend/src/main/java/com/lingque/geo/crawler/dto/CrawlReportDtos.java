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
        Integer totalUniqueQuestions,  // 独立问题数
        Integer totalEngineQueries,   // AI 引擎检索总次数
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
        Map<String, Integer> categoryQuestionCounts,  // 各分类问题数量
        Map<String, Integer> categoryMentionCounts,  // 各分类品牌提及数量
        List<QuestionResult> questionResults,  // 逐题详细结果
        ScoreBreakdown scoreBreakdown,  // GEO 分项得分拆解
        List<EngineStat> engineStats,  // 多 AI 引擎统计对比
        List<DomainCitation> domainCitations  // 权威信源与引用分布
    ) {}

    /** AI 引擎表现统计 */
    public record EngineStat(
        String engineCode,  // deepseek/qwen/zhipu/openai/perplexity
        String engineName,  // DeepSeek-R1 / 通义千问 / 智谱清言 / ChatGPT
        Integer totalQueries,  // 总查询题数
        Integer mentionCount,  // 品牌提及题数
        Double mentionRate,  // 提及率 (%)
        Integer recommendedCount,  // 明确推荐题数
        Double recommendRate  // 明确推荐率 (%)
    ) {}

    /** 权威信源引用统计 */
    public record DomainCitation(
        String domain,  // baike.baidu.com / zhihu.com / csdn.net / official
        String domainLabel,  // 百度百科 / 知乎 / CSDN / 品牌官网
        Integer count,  // 被引频次
        Double share  // 占总信源百分比 (%)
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

    /** 逐题详细结果 */
    public record QuestionResult(
        String question,  // 问题文本
        String category,  // 问题分类
        String categoryLabel,  // 分类中文名
        Boolean brandMentioned,  // 品牌是否被提及
        Integer mentionCount,  // 提及次数
        Integer answerLength,  // 回答长度
        String answerPreview,  // 回答预览（前150字）
        String status,  // SUCCESS/FAILED
        Double individualScore,  // 单题得分（0-5）
        String sentimentType, // 情感倾向 POSITIVE/NEUTRAL/NEGATIVE
        Boolean isCoreRecommendation // 是否核心推荐
    ) {}

    /** GEO 分项得分拆解 */
    public record ScoreBreakdown(
        Double nationalScore,  // 全国提及率贡献 (0-40)
        Double recommendScore,  // 推荐率贡献 (0-40)
        Double categoryScore,  // 分类得分贡献 (0-20)
        String nationalLabel,  // 全国提及率标签
        String recommendLabel,  // 推荐率标签
        String categoryLabel  // 分类得分标签
    ) {}
}
