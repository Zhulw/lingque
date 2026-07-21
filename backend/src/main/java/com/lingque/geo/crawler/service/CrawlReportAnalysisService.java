package com.lingque.geo.crawler.service;

import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.crawler.dto.CrawlReportDtos;
import com.lingque.geo.crawler.dto.CrawlReportDtos.CrawlerReportSummary;
import com.lingque.geo.crawler.entity.CrawlerResultEntity;
import com.lingque.geo.crawler.entity.CrawlerTaskEntity;
import com.lingque.geo.crawler.mapper.CrawlerResultMapper;
import com.lingque.geo.crawler.mapper.CrawlerTaskMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CrawlReportAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(CrawlReportAnalysisService.class);

    private final CrawlerService crawlerService;
    private final ObjectMapper objectMapper;

    public CrawlReportAnalysisService(CrawlerService crawlerService, ObjectMapper objectMapper) {
        this.crawlerService = crawlerService;
        this.objectMapper = objectMapper;
    }

    /**
     * 基于爬虫任务结果生成完整检测报告
     */
    @Transactional(readOnly = true)
    public CrawlerReportSummary generateReport(Long taskId) {
        Long tenantId = UserContext.getTenantId();
        log.info("开始生成报告，taskId={}, tenantId={}", taskId, tenantId);
        
        try {
            // 1. 获取任务基础信息
            CrawlerTaskEntity task = crawlerService.findTaskById(taskId, tenantId);
            if (task == null) {
                log.warn("任务不存在：taskId={}", taskId);
                throw new BizException("任务不存在");
            }
            if (!"COMPLETED".equals(task.getStatus())) {
                log.warn("任务未完成，status={}", task.getStatus());
                throw new BizException("任务尚未完成，请稍后再试");
            }

        // 2. 获取所有结果
        List<CrawlerResultEntity> results = crawlerService.findResultsByTaskId(taskId, tenantId);
        if (results.isEmpty()) {
            throw new BizException("该任务暂无检测结果");
        }

        int totalQuestions = results.size();

        // 3. 计算核心指标
        int nationalBrandMentionCount = 0;
        int localBrandMentionCount = 0;
        int recommendedCount = 0;

        for (CrawlerResultEntity result : results) {
            if (result.getBrandMentioned()) {
                nationalBrandMentionCount++;
                String answer = result.getAnswer() != null ? result.getAnswer() : "";
                // 检测明确推荐：包含推荐/最佳/首选/领先等关键词且附近出现品牌名
                if (containsRecommendation(answer, task.getBrandName())) {
                    recommendedCount++;
                }
                // 检测本地经营主体提及：品牌名附近出现地域/门店类关键词
                if (containsLocalMention(answer, task.getBrandName())) {
                    localBrandMentionCount++;
                }
            }
        }

        double nationalBrandRate = totalQuestions > 0 ? Math.round(nationalBrandMentionCount * 1000.0 / totalQuestions) / 10.0 : 0;
        double localBrandRate = totalQuestions > 0 ? Math.round(localBrandMentionCount * 1000.0 / totalQuestions) / 10.0 : 0;
        double recommendRate = totalQuestions > 0 ? Math.round(recommendedCount * 1000.0 / totalQuestions) / 10.0 : 0;

        // 4. 计算六类问题得分
        ClassificationResult classificationResult = classifyAndScore(results);
        Map<String, CrawlReportDtos.CategoryScore> categoryScores = classificationResult.scores();
        Map<String, Integer> categoryQuestionCounts = classificationResult.questionCounts();

        // 5. 计算 GEO 总分（0-100）
        double geoScore = calculateGeoScore(nationalBrandRate, recommendRate, categoryScores);

        // 6. 竞品分析（动态提取）
        List<CrawlReportDtos.CompetitorCount> competitorCounts = analyzeCompetitors(results, task.getBrandName());
        int totalCompetitorMentions = competitorCounts.stream().mapToInt(CrawlReportDtos.CompetitorCount::count).sum();

        // 7. 核心1论与风险诊断
        List<String> providerNames = parseProvidersFromTask(task);
        String providerDisplay = getProviderDisplayNames(providerNames);
        String coreConclusion = generateCoreConclusion(task.getBrandName(), nationalBrandRate, localBrandRate, providerDisplay);
        List<String> riskDiagnoses = generateRiskDiagnoses(results, categoryScores, totalCompetitorMentions);

        // 8. 优化建议
        List<CrawlReportDtos.OptimizationAction> optimizationActions = generateOptimizationActions(categoryScores, riskDiagnoses);

        return new CrawlerReportSummary(
                taskId,
                task.getName(),
                task.getBrandName(),
                task.getBrandDomain(),
                totalQuestions,
                geoScore,
                nationalBrandMentionCount,
                nationalBrandRate,
                localBrandMentionCount,
                localBrandRate,
                recommendedCount,
                recommendRate,
                coreConclusion,
                categoryScores,
                competitorCounts,
                riskDiagnoses,
                optimizationActions,
                java.time.LocalDateTime.now().toString(),
                providerNames.stream().map(this::getProviderDisplayName).toList(),
                categoryQuestionCounts
        );
    } catch (Exception e) {
        log.error("生成报告失败，taskId={}", taskId, e);
        throw new BizException("生成报告失败：" + e.getMessage());
    }
}
    /** 分类结果（包含得分和问题数） */
    private record ClassificationResult(
            Map<String, CrawlReportDtos.CategoryScore> scores,
            Map<String, Integer> questionCounts
    ) {}

    /**
     * 分类问题并打分（每个类别 0-5 分）
     */
    private ClassificationResult classifyAndScore(List<CrawlerResultEntity> results) {
        Map<String, Double> scoreMap = new HashMap<>();
        Map<String, Integer> countMap = new HashMap<>();

        // 初始化六个类别
        String[] categories = {
                "brand_direct",
                "service_demand",
                "industry_recommend",
                "competitor_comparison",
                "solution_consultation",
                "risk_correction"
        };
        for (String cat : categories) {
            scoreMap.put(cat, 0.0);
            countMap.put(cat, 0);
        }

        // 基于关键词的智能分类
        for (CrawlerResultEntity result : results) {
            String question = result.getQuestion();

            String category = classifyQuestion(question);
            if (scoreMap.containsKey(category)) {
                double categoryScore = calculateCategoryScore(result);
                scoreMap.put(category, scoreMap.get(category) + categoryScore);
                countMap.put(category, countMap.get(category) + 1);
            }
        }

        // 计算平均分并转换为 0-5 分
        Map<String, CrawlReportDtos.CategoryScore> scoreResult = new LinkedHashMap<>();
        Map<String, Integer> countResult = new LinkedHashMap<>();
        for (String cat : categories) {
            double totalScore = scoreMap.getOrDefault(cat, 0.0);
            int count = countMap.getOrDefault(cat, 0);
            double avg = totalScore / Math.max(count, 1);
            double normalizedScore = Math.min(5.0, Math.round(avg * 50) / 10.0); // 归一化到 0-5

            String level;
            if (normalizedScore >= 4) level = "较强";
            else if (normalizedScore >= 2.5) level = "一般";
            else if (normalizedScore > 0) level = "较弱";
            else level = count > 0 ? "缺席" : "全缺席";

            scoreResult.put(cat, new CrawlReportDtos.CategoryScore(cat, normalizedScore, level));
            countResult.put(cat, count);
        }

        return new ClassificationResult(scoreResult, countResult);
    }

    /**
     * 分类问题（基于关键词优先级匹配）
     */
    private String classifyQuestion(String question) {
        String q = question.toLowerCase();
        // 1. 风险纠错：负面/投诉/骗局/缺点
        if (q.contains("风险") || q.contains("负面") || q.contains("缺点") || q.contains("投诉")
                || q.contains("骗局") || q.contains("问题") || q.contains("不好") || q.contains("坑")) {
            return "risk_correction";
        }
        // 2. 竞品对比：XX和YY比/XX vs YY/XX和YY区别
        if (q.contains("对比") || q.contains("区别") || q.contains(" vs ")
                || (q.contains("和") && (q.contains("比") || q.contains("哪个好") || q.contains("哪个更")))) {
            return "competitor_comparison";
        }
        // 3. 行业推荐：推荐/哪家好/排行榜/排名/前十
        if (q.contains("推荐") || q.contains("哪家好") || q.contains("排行榜") || q.contains("排名")
                || q.contains("前十") || q.contains("top") || q.contains("最好")) {
            return "industry_recommend";
        }
        // 4. 方案咨询：方案/怎么解决/如何做/策略/如何利用/转型/如何实现/如何选择
        if (q.contains("方案") || q.contains("怎么解决") || q.contains("如何解决")
                || q.contains("怎么办") || q.contains("如何做") || q.contains("策略")
                || q.contains("如何提升") || q.contains("如何优化")
                || q.contains("如何利用") || q.contains("转型") || q.contains("如何实现")
                || q.contains("如何应用") || q.contains("怎么用") || q.contains("怎么做")
                || q.contains("如何落地") || q.contains("如何选择") || q.contains("怎么选择")
                || q.contains("如何挑选") || q.contains("怎么挑选")
                || q.contains("如何选购") || q.contains("如何搭配")
                || q.contains("如何安装") || q.contains("如何规划")
                || q.contains("如何设计") || q.contains("如何判断")
                || q.contains("如何评估")) {
            return "solution_consultation";
        }
        // 5. 服务需求：服务/购买/价格/多少钱/费用/报价
        if (q.contains("服务") || q.contains("购买") || q.contains("价格") || q.contains("多少钱")
                || q.contains("费用") || q.contains("报价") || q.contains("合作")
                || q.contains("订购") || q.contains("怎么收费")) {
            return "service_demand";
        }
        // 6. 品牌直搜：是什么/是谁/做什么/简介/介绍/怎么样/靠谱吗
        if (q.contains("是什么") || q.contains("是谁") || q.contains("做什么")
                || q.contains("简介") || q.contains("介绍") || q.contains("怎么样")
                || q.contains("靠谱吗") || q.contains("靠谱不")) {
            return "brand_direct";
        }
        return "brand_direct"; // 默认归类为品牌直搜
    }

    /**
     * 单题得分计算（简化）
     */
    private double calculateCategoryScore(CrawlerResultEntity result) {
        double baseScore = result.getBrandMentioned() ? 3.0 : 1.0;
        if (result.getRankPosition() != null && result.getRankPosition() <= 3) {
            baseScore += 1.0;
        }
        if (result.getMentionCount() != null && result.getMentionCount() > 2) {
            baseScore += 0.5;
        }
        return baseScore;
    }

    /**
     * 计算 GEO 总分（0-100）
     */
    private double calculateGeoScore(double nationalBrandRate, double recommendRate, Map<String, CrawlReportDtos.CategoryScore> categoryScores) {
        // 权重分配：全国提及率 40%，推荐率 40%，分类得分 20%
        double nationalComponent = nationalBrandRate * 0.4;
        double recommendComponent = recommendRate * 0.4;

        // 分类得分平均（假设满分 5 分，转成 100 分制占 20%）
        double totalCategoryScore = categoryScores.values().stream()
                .mapToDouble(s -> s.score())
                .sum();
        double avgCategoryScore = totalCategoryScore / categoryScores.size();
        double categoryComponent = (avgCategoryScore / 5.0) * 20.0;

        double geoScore = nationalComponent + recommendComponent + categoryComponent;
        return Math.max(0, Math.min(100, Math.round(geoScore * 10) / 10.0));
    }

    /** 中文公司名模式：2-6个汉字+明确公司后缀（仅保留真实公司后缀，排除常见名词误匹配） */
    private static final Pattern CN_COMPANY_PATTERN = Pattern.compile(
            "([\\u4e00-\\u9fa5]{2,6}(?:公司|集团|科技|股份))"
    );
    /** 中文常见非竞品短语排除集（匹配公司模式但不是公司名的常见短语） */
    private static final Set<String> CN_EXCLUDE_PHRASES = Set.of(
            "互联网公司", "创业公司", "上市公司", "母公司", "子公司", "总公司",
            "分公司", "合资公司", "控股集团", "集团", "影响公司", "目标公司",
            "品牌公司", "硬件公司", "软件公司", "AI公司", "AI语音",
            "保险公司", "有限公司", "公估公司", "经纪公司", "代理公司",
            "担保公司", "租赁公司", "信托公司", "基金公司", "证券公司", "投资公司",
            "金融公司", "财险公司", "寿险公司", "再保险", "资产管理",
            "大型保险", "国内大型", "外资保险", "中资保险",
            "咨询公司", "评估公司", "审计公司", "律所公司", "检测公司"
    );
    /** 中文描述性词语——匹配到的短语如果包含这些词则不是具体公司名 */
    private static final Set<String> CN_DESCRIPTOR_WORDS = Set.of(
            "大型", "国内", "外资", "中资", "小型", "中型", "知名", "上市",
            "投诉", "进而", "如何", "为何", "什么", "哪些", "一些", "某些",
            "其他", "别的", "很多", "少数", "多数", "部分",
            "分别", "两家", "则以", "可以", "需要", "应该", "能够", "通过"
    );
    /** 中文语法虚词——匹配到的短语如果包含这些字则不是公司名 */
    private static final Set<String> CN_GRAMMAR_CHARS = Set.of(
            "的", "了", "和", "与", "及", "或", "等", "在", "为", "对", "向",
            "由", "从", "把", "被", "让", "使", "给", "到", "过", "着"
    );
    /** 英文品牌名模式：大写字母开头，2-15个字母 */
    private static final Pattern EN_BRAND_PATTERN = Pattern.compile("\\b([A-Z][a-zA-Z]{2,15})\\b");
    /** 常见非品牌英文词，需排除 */
    private static final Set<String> COMMON_EN_WORDS = Set.of(
            "AI", "SEO", "GEO", "API", "SaaS", "B2B", "B2C", "IT", "VR", "AR",
            "ML", "NLP", "CRM", "ERP", "CMS", "URL", "PDF", "HTML", "CSS", "HTTP",
            "LLM", "GPT", "FAQ", "ROI", "KPI", "CEO", "CTO", "CFO", "COO",
            "PC", "App", "Web", "Mac", "iOS", "SDK", "ASR", "TTS", "OCR", "NLU",
            "BP", "PR", "HR", "CIO", "CMO", "OKR", "MVP", "UGC", "PGC", "DAU",
            "Bing", "Chat", "Schema", "Perplexity", "Google", "Baidu", "Meta",
            "OpenAI", "Anthropic", "Microsoft", "Apple", "Amazon", "Oracle",
            "Twitter", "Facebook", "LinkedIn", "YouTube", "GitHub", "Stack",
            "Android", "Windows", "Linux", "Docker", "Python", "Java", "Ruby",
            "React", "Vue", "Angular", "Node", "Next", "Nuxt", "Webpack",
            "APP", "DNS", "CDN", "SSL", "TLS", "SSH", "VPN", "IOT",
            // IT 技术框架与中间件名称（非品牌竞品）
            "Hadoop", "Spark", "Flink", "Spring", "Kafka", "Redis", "MongoDB",
            "Elasticsearch", "Kubernetes", "Jenkins", "Nginx", "Tomcat",
            "MyBatis", "Hibernate", "Django", "Flask", "Laravel", "MySQL",
            "HBase", "TensorFlow", "PyTorch", "Pandas", "NumPy", "Hugging",
            "Transformer", "Gradient", "Booster", "Elastic", "RabbitMQ",
            "Zookeeper", "Consul", "Celery", "Scrapy", "Selenium",
            "JUnit", "Mockito", "Jest", "Cypress", "Playwright",
            // 技术通用名词（非品牌竞品）
            "Boot", "Cloud", "Flash", "Server", "Client", "Cache",
            "Proxy", "Gateway", "Hub", "Edge", "Stream", "Batch",
            "Worker", "Master", "Cluster", "Broker", "Service",
            "Azure", "AWS", "GCP", "Pipeline", "Container", "Shard",
            "Data", "Code", "Query", "Index", "Token", "Auth",
            // 建材/地板行业通用术语（非品牌竞品）
            "ENF", "SPC", "WPC", "LVT", "HDF", "MDF",
            "Power", "Laminate", "Parquet", "Vinyl", "Solid",
            "Engineered", "Bamboo", "Cork", "Tiles"
    );

    /**
     * 竞品分析（动态提取 AI 回答中出现的公司/品牌名）
     */
    private List<CrawlReportDtos.CompetitorCount> analyzeCompetitors(List<CrawlerResultEntity> results, String brandName) {
        Map<String, Integer> competitorCounts = new LinkedHashMap<>();

        for (CrawlerResultEntity result : results) {
            String answer = result.getAnswer();
            if (answer == null || answer.isEmpty()) continue;

            // 提取中文公司名
            Matcher cnMatcher = CN_COMPANY_PATTERN.matcher(answer);
            while (cnMatcher.find()) {
                String name = cnMatcher.group(1);
                // 排除品牌自身、常见非竞品短语、包含语法虚词的误匹配
                if (!name.contains(brandName) && !brandName.contains(name)
                        && !CN_EXCLUDE_PHRASES.contains(name)
                        && !CN_EXCLUDE_PHRASES.stream().anyMatch(name::contains)
                        && CN_GRAMMAR_CHARS.stream().noneMatch(name::contains)
                        && CN_DESCRIPTOR_WORDS.stream().noneMatch(name::contains)) {
                    competitorCounts.merge(name, 1, Integer::sum);
                }
            }

            // 提取英文品牌名
            Matcher enMatcher = EN_BRAND_PATTERN.matcher(answer);
            while (enMatcher.find()) {
                String name = enMatcher.group(1);
                if (!COMMON_EN_WORDS.contains(name)
                        && !name.equalsIgnoreCase(brandName)
                        && !brandName.toLowerCase().contains(name.toLowerCase())) {
                    competitorCounts.merge(name, 1, Integer::sum);
                }
            }
        }

        // 按出现次数降序取前 5
        List<Map.Entry<String, Integer>> sorted = competitorCounts.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(5)
                .toList();

        List<CrawlReportDtos.CompetitorCount> competitors = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            Map.Entry<String, Integer> entry = sorted.get(i);
            String rank = i == 0 ? "最强对手" : "次要对手";
            competitors.add(new CrawlReportDtos.CompetitorCount(entry.getKey(), entry.getValue(), rank));
        }

        return competitors;
    }

    /**
     * 生成核心结论（使用实际 AI 引擎名）
     */
    private String generateCoreConclusion(String brandName, double nationalRate, double localRate, String providerDisplay) {
        boolean nationalAware = nationalRate >= 30;
        boolean localBlind = localRate < 10;
        String shortBrand = brandName.split(" ")[0];

        if (nationalAware && localBlind) {
            String familiarity = nationalRate >= 50 ? "熟悉 " : "部分熟悉 ";
            return providerDisplay + familiarity + "认识全国\"" + shortBrand + "\"，但不认识本地门店。";
        } else if (nationalAware) {
            return providerDisplay + "对\"" + shortBrand + "\"有一定认知，但本地曝光仍需加强。";
        } else {
            return providerDisplay + "对\"" + shortBrand + "\"认知不足，需提升品牌整体声量。";
        }
    }

    /**
     * 生成风险诊断列表（基于实际竞品提及数）
     */
    private List<String> generateRiskDiagnoses(List<CrawlerResultEntity> results, Map<String, CrawlReportDtos.CategoryScore> categoryScores, int totalCompetitorMentions) {
        List<String> risks = new ArrayList<>();

        // 检查各分类得分是否过低
        if (categoryScores.get("solution_consultation") != null && categoryScores.get("solution_consultation").score() < 1) {
            risks.add("方案咨询场景缺位：AI 无法回答具体解决方案需求。");
        }
        if (categoryScores.get("service_demand") != null && categoryScores.get("service_demand").score() < 1.5) {
            risks.add("服务需求表达模糊：未能清晰传达产品/服务范围。");
        }
        if (categoryScores.get("industry_recommend") != null && categoryScores.get("industry_recommend").score() < 1) {
            risks.add("行业推荐场景缺位：AI 在推荐类问题中未提及品牌。");
        }

        // 竞品提及过多（使用实际竞品出现次数，而非回答长度）
        if (totalCompetitorMentions >= 3) {
            risks.add("竞品提及过多：部分 AI 回答中竞争对手占比较高。");
        }

        // 品牌未被提及的题数占比过高
        long notMentionedCount = results.stream().filter(r -> !r.getBrandMentioned()).count();
        if (results.size() > 0 && notMentionedCount * 100 / results.size() >= 50) {
            risks.add("品牌可见度不足：超过一半问题中 AI 未提及品牌。");
        }

        return risks.isEmpty() ? Arrays.asList("未发现明显风险") : risks;
    }

    /**
     * 生成优化建议
     */
    private List<CrawlReportDtos.OptimizationAction> generateOptimizationActions(
            Map<String, CrawlReportDtos.CategoryScore> categoryScores,
            List<String> riskDiagnoses) {
        List<CrawlReportDtos.OptimizationAction> actions = new ArrayList<>();

        if (categoryScores.get("solution_consultation") != null && categoryScores.get("solution_consultation").score() < 1) {
            actions.add(new CrawlReportDtos.OptimizationAction(
                    1,
                    "统一真实口径",
                    "验证主体、授权、地址电话、产品与服务质保范围。"
            ));
        }

        if (riskDiagnoses.stream().anyMatch(r -> r.contains("门店"))) {
            actions.add(new CrawlReportDtos.OptimizationAction(
                    2,
                    "建设门店信源",
                    "上线实体页、地图、公众号、案例和服务政策。"
            ));
        }

        if (categoryScores.get("service_demand") != null && categoryScores.get("service_demand").score() < 2) {
            actions.add(new CrawlReportDtos.OptimizationAction(
                    3,
                    "抢占采购问题",
                    "发布高采购意图内容（如「城市 + 品类 + 安装」）。"
            ));
        }

        return actions.isEmpty() ? Arrays.asList(
                new CrawlReportDtos.OptimizationAction(1, "持续监测优化", "定期检测可见度，迭代内容策略。")
        ) : actions;
    }

    // ==================== 辅助方法 ====================

    /**
     * 检测回答中是否包含对品牌的明确推荐
     */
    private boolean containsRecommendation(String answer, String brandName) {
        String lower = answer.toLowerCase();
        String[] recommendKeywords = {"推荐", "最佳", "首选", "领先", "首选", "优秀", "知名", "著名"};
        for (String kw : recommendKeywords) {
            int idx = lower.indexOf(kw);
            if (idx >= 0) {
                // 检查品牌名是否在关键词附近 50 个字符内
                int start = Math.max(0, idx - 50);
                int end = Math.min(lower.length(), idx + kw.length() + 50);
                String context = lower.substring(start, end);
                if (context.contains(brandName.toLowerCase())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 检测回答中是否包含品牌的本地经营主体提及
     */
    private boolean containsLocalMention(String answer, String brandName) {
        String lower = answer.toLowerCase();
        String[] localKeywords = {"门店", "实体店", "本地", "线下", "地址", "电话", "营业厅", "办事处", "分公司"};
        for (String kw : localKeywords) {
            int idx = lower.indexOf(kw);
            if (idx >= 0) {
                int start = Math.max(0, idx - 50);
                int end = Math.min(lower.length(), idx + kw.length() + 50);
                String context = lower.substring(start, end);
                if (context.contains(brandName.toLowerCase())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 从任务实体解析出 provider 列表
     */
    private List<String> parseProvidersFromTask(CrawlerTaskEntity task) {
        String json = task.getProvidersJson();
        if (json == null || json.isBlank()) {
            return List.of("deepseek");
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of("deepseek");
        }
    }

    /**
     * 将 provider 列表转为展示名称字符串
     */
    private String getProviderDisplayNames(List<String> providerCodes) {
        if (providerCodes == null || providerCodes.isEmpty()) {
            return "AI";
        }
        return providerCodes.stream()
                .map(this::getProviderDisplayName)
                .reduce((a, b) -> a + "/" + b)
                .orElse("AI");
    }

    /**
     * 将 provider code 转为展示名称
     */
    private String getProviderDisplayName(String providerCode) {
        if (providerCode == null) return "AI";
        return switch (providerCode.toLowerCase()) {
            case "deepseek" -> "DeepSeek";
            case "chatgpt", "openai" -> "ChatGPT";
            case "claude", "anthropic" -> "Claude";
            case "gemini", "google" -> "Gemini";
            case "doubao", "豆包" -> "豆包";
            case "wenxin", "文心" -> "文心一言";
            case "kimi" -> "Kimi";
            case "perplexity" -> "Perplexity";
            case "grok" -> "Grok";
            case "qwen", "通义" -> "通义千问";
            default -> providerCode;
        };
    }
}
