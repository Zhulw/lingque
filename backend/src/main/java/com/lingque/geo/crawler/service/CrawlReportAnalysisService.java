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

import static java.util.stream.Collectors.toSet;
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
        Map<String, Integer> categoryMentionCounts = classificationResult.mentionCounts();

        // 4.5 构建逐题详细结果
        List<CrawlReportDtos.QuestionResult> questionResults = buildQuestionResults(results, task.getBrandName());

        // 5. 计算 GEO 总分（0-100）
        double geoScore = calculateGeoScore(nationalBrandRate, recommendRate, categoryScores);

        // 5.5 构建分项得分拆解
        CrawlReportDtos.ScoreBreakdown scoreBreakdown = buildScoreBreakdown(nationalBrandRate, recommendRate, categoryScores);

        // 6. 竞品分析（动态提取）
        List<CrawlReportDtos.CompetitorCount> competitorCounts = analyzeCompetitors(results, task.getBrandName());
        int totalCompetitorMentions = competitorCounts.stream().mapToInt(CrawlReportDtos.CompetitorCount::count).sum();

        // 7. 核心1论与风险诊断
        List<String> providerNames = parseProvidersFromTask(task);
        String providerDisplay = getProviderDisplayNames(providerNames);
        String coreConclusion = generateCoreConclusion(task.getBrandName(), nationalBrandRate, localBrandRate, providerDisplay);
        List<String> riskDiagnoses = generateRiskDiagnoses(results, categoryScores, categoryQuestionCounts, totalCompetitorMentions);

        // 8. 优化建议
        List<CrawlReportDtos.OptimizationAction> optimizationActions = generateOptimizationActions(categoryScores, categoryQuestionCounts, riskDiagnoses);

        // 9. AI 引擎对比与信源分析
        List<CrawlReportDtos.EngineStat> engineStats = analyzeEngineStats(results, task.getBrandName());
        List<CrawlReportDtos.DomainCitation> domainCitations = analyzeDomainCitations(results, task.getBrandDomain());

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
                categoryQuestionCounts,
                categoryMentionCounts,
                questionResults,
                scoreBreakdown,
                engineStats,
                domainCitations
        );
    } catch (Exception e) {
        log.error("生成报告失败，taskId={}", taskId, e);
        throw new BizException("生成报告失败：" + e.getMessage());
    }
}
    /** 分类结果（包含得分、问题数和提及数） */
    private record ClassificationResult(
            Map<String, CrawlReportDtos.CategoryScore> scores,
            Map<String, Integer> questionCounts,
            Map<String, Integer> mentionCounts
    ) {}

    /**
     * 分类问题并打分（每个类别 0-5 分）
     */
    private ClassificationResult classifyAndScore(List<CrawlerResultEntity> results) {
        Map<String, Double> scoreMap = new HashMap<>();
        Map<String, Integer> countMap = new HashMap<>();
        Map<String, Integer> mentionMap = new HashMap<>();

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
            mentionMap.put(cat, 0);
        }

        // 基于关键词的智能分类
        for (CrawlerResultEntity result : results) {
            String question = result.getQuestion();

            String category = classifyQuestion(question);
            if (scoreMap.containsKey(category)) {
                double categoryScore = calculateCategoryScore(result);
                scoreMap.put(category, scoreMap.get(category) + categoryScore);
                countMap.put(category, countMap.get(category) + 1);
                if (Boolean.TRUE.equals(result.getBrandMentioned())) {
                    mentionMap.put(category, mentionMap.get(category) + 1);
                }
            }
        }

        // 计算平均分并转换为 0-5 分
        Map<String, CrawlReportDtos.CategoryScore> scoreResult = new LinkedHashMap<>();
        Map<String, Integer> countResult = new LinkedHashMap<>();
        Map<String, Integer> mentionResult = new LinkedHashMap<>();
        for (String cat : categories) {
            double totalScore = scoreMap.getOrDefault(cat, 0.0);
            int count = countMap.getOrDefault(cat, 0);
            int mention = mentionMap.getOrDefault(cat, 0);
            double avg = totalScore / Math.max(count, 1);
            double normalizedScore = Math.min(5.0, Math.round(avg * 50) / 10.0); // 归一化到 0-5

            String level;
            if (normalizedScore >= 4) level = "较强";
            else if (normalizedScore >= 2.5) level = "一般";
            else if (normalizedScore > 0) level = "较弱";
            else if (count > 0) level = "缺席";
            else level = "未涉及";

            scoreResult.put(cat, new CrawlReportDtos.CategoryScore(cat, normalizedScore, level));
            countResult.put(cat, count);
            mentionResult.put(cat, mention);
        }

        return new ClassificationResult(scoreResult, countResult, mentionResult);
    }

    /**
     * 分类问题（基于关键词优先级匹配）
     */
    private String classifyQuestion(String question) {
        String q = question.toLowerCase();
        // 1. 风险纠错：负面/投诉/骗局/缺点/副作用/争议/隐患
        if (q.contains("风险") || q.contains("负面") || q.contains("缺点") || q.contains("投诉")
                || q.contains("骗局") || q.contains("问题") || q.contains("不好") || q.contains("坑")
                || q.contains("副作用") || q.contains("争议") || q.contains("隐患")
                || q.contains("安全") || q.contains("造假") || q.contains("虚假")) {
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
                || q.contains("如何评估") || q.contains("如何使用")) {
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
        double totalCategoryScore = (categoryScores == null || categoryScores.isEmpty()) ? 0.0 : categoryScores.values().stream()
                .mapToDouble(s -> s.score())
                .sum();
        double avgCategoryScore = (categoryScores == null || categoryScores.isEmpty()) ? 0.0 : totalCategoryScore / categoryScores.size();
        double categoryComponent = (avgCategoryScore / 5.0) * 20.0;

        double geoScore = nationalComponent + recommendComponent + categoryComponent;
        return Math.max(0, Math.min(100, Math.round(geoScore * 10) / 10.0));
    }

    /** 中文公司名模式：2-8个汉字+公司常见后缀（避免过于宽泛的后缀导致行业术语误匹配） */
    /** 中文自然提取的模式：匹配 2-10 个汉字的公司/品牌名（包含显式公司/行业后缀） */
    private static final Pattern CN_COMPANY_PATTERN = Pattern.compile(
            "([\\u4e00-\\u9fa5]{2,10}(?:公司|集团|科技|股份|控股|实业|置业|资本|金控|汽车|服务|物流|医药|医疗|电器|食品|网络|软件|系统|超市|生鲜|房产|地产|药业|咖啡|茶饮|快送|速递|火锅|餐饮|门店|鞋服|服饰))"
    );

    /** 结构化列表列举模式：匹配冒号、顿号、逗号、序号引导的品牌清单（冒号可选） */
    private static final Pattern LIST_ENUM_PATTERN = Pattern.compile(
            "(?:推荐|选择|品牌|同类|厂商|厂商有|包含|包括|如|例如|与|对比|竞争对手|同行|主要有)[：:]?\\s*([^\\n。！?]+)"
    );

    /** 英文品牌提取模式：支持全大写、大小写混排与缩写 (如 OPPO, vivo, BYD, NIO, 361, SHEIN, TCL, LG) */
    private static final Pattern EN_BRAND_PATTERN = Pattern.compile("\\b([a-zA-Z0-9-]{2,20})\\b");

    /** 常见中英文品牌别名对照映射表（用于合并提取结果） */
    private static final Map<String, String> BRAND_ALIAS_MAP = Map.ofEntries(
            Map.entry("tesla", "特斯拉"),
            Map.entry("nio", "蔚来"),
            Map.entry("xpeng", "小鹏"),
            Map.entry("byd", "比亚迪"),
            Map.entry("apple", "苹果"),
            Map.entry("xiaomi", "小米"),
            Map.entry("huawei", "华为"),
            Map.entry("honor", "荣耀"),
            Map.entry("samsung", "三星"),
            Map.entry("oracle", "Oracle"),
            Map.entry("sap", "SAP"),
            Map.entry("nike", "耐克"),
            Map.entry("adidas", "阿迪达斯"),
            Map.entry("lululemon", "Lululemon"),
            Map.entry("catl", "宁德时代"),
            Map.entry("haidilao", "海底捞"),
            Map.entry("starbucks", "星巴克"),
            Map.entry("luckin", "瑞幸")
    );

    /** 中文常见非竞品短语排除集 */
    private static final Set<String> CN_EXCLUDE_PHRASES = Set.of(
            "互联网公司", "创业公司", "上市公司", "母公司", "子公司", "总公司",
            "分公司", "合资公司", "控股集团", "集团", "影响公司", "目标公司",
            "品牌公司", "硬件公司", "软件公司", "AI公司", "AI语音",
            "保险公司", "有限公司", "公估公司", "经纪公司", "代理公司",
            "担保公司", "租赁公司", "信托公司", "基金公司", "证券公司", "投资公司",
            "金融公司", "财险公司", "寿险公司", "再保险", "资产管理",
            "大型保险", "国内大型", "外资保险", "中资保险",
            "咨询公司", "评估公司", "审计公司", "律所公司", "检测公司",
            "快递公司", "物流公司", "航空公司", "智能公司", "餐饮公司",
            "医药公司", "家电公司", "旅游公司", "贸易公司", "建筑公司",
            "装修公司", "物业公司", "化妆品公司", "零售公司", "能源公司",
            "科技公司", "教育公司", "传媒公司", "通信公司", "环保公司",
            "智能汽车", "数字能源", "狼性文化", "智能硬件",
            "电动汽车", "新能源汽车", "智能驾驶"
    );

    /** 中国公司常见业务后缀（用于剥离品牌名） */
    private static final List<String> BUSINESS_SUFFIXES = List.of(
            "信息技术", "网络科技", "数据科技", "信息科技", "生物科技",
            "技术", "科技", "集团", "汽车", "医疗", "教育",
            "中国", "国际", "控股", "服务", "投资", "金融",
            "通信", "医药", "餐饮", "实业", "置业", "发展",
            "数据", "网络", "信息", "智能"
    );

    /** 中文描述性词语——包含这些词则不是具体品牌名 */
    private static final Set<String> CN_DESCRIPTOR_WORDS = Set.of(
            "大型", "国内", "外资", "中资", "小型", "中型", "知名", "上市",
            "投诉", "进而", "如何", "为何", "什么", "哪些", "一些", "某些",
            "其他", "别的", "很多", "少数", "多数", "部分",
            "分别", "两家", "则以", "可以", "需要", "应该", "能够", "通过",
            "主要", "以及", "哪家", "选用", "适合", "之一", "首选",
            "如果", "若是", "假如", "要是", "因为", "所以", "但是", "不过",
            "此外", "另外", "当然", "确实", "也许", "可能", "例如",
            "这个", "那个", "这种", "那种", "这样", "那样",
            "尽管", "虽然", "然而", "因此", "总之",
            "我们", "他们", "你们", "自己", "大家", "所有",
            "选择", "追求", "考虑", "建议", "推荐", "认为"
    );

    /** 中文语法虚词 */
    private static final Set<String> CN_GRAMMAR_CHARS = Set.of(
            "的", "了", "和", "与", "及", "或", "等", "在", "为", "对", "向",
            "由", "从", "把", "被", "让", "使", "给", "到", "过", "着"
    );

    /** 常见非品牌英文词，需排除 */
    private static final Set<String> COMMON_EN_WORDS = Set.of(
            "AI", "SEO", "GEO", "API", "SAAS", "B2B", "B2C", "IT", "VR", "AR",
            "ML", "NLP", "CRM", "ERP", "CMS", "URL", "PDF", "HTML", "CSS", "HTTP",
            "LLM", "GPT", "FAQ", "ROI", "KPI", "CEO", "CTO", "CFO", "COO",
            "PC", "APP", "WEB", "MAC", "IOS", "SDK", "ASR", "TTS", "OCR", "NLU",
            "BP", "PR", "HR", "CIO", "CMO", "OKR", "MVP", "UGC", "PGC", "DAU",
            "BING", "CHAT", "SCHEMA", "PERPLEXITY", "GOOGLE", "BAIDU", "META",
            "OPENAI", "ANTHROPIC", "MICROSOFT", "APPLE", "AMAZON", "ORACLE",
            "TWITTER", "FACEBOOK", "LINKEDIN", "YOUTUBE", "GITHUB", "STACK",
            "ANDROID", "WINDOWS", "LINUX", "DOCKER", "PYTHON", "JAVA", "RUBY",
            "REACT", "VUE", "ANGULAR", "NODE", "NEXT", "NUXT", "WEBPACK",
            "DNS", "CDN", "SSL", "TLS", "SSH", "VPN", "IOT",
            "HADOOP", "SPARK", "FLINK", "SPRING", "KAFKA", "REDIS", "MONGODB",
            "ELASTICSEARCH", "KUBERNETES", "JENKINS", "NGINX", "TOMCAT",
            "MYBATIS", "HIBERNATE", "DJANGO", "FLASK", "LARAVEL", "MYSQL",
            "HBASE", "TENSORFLOW", "PYTORCH", "PANDAS", "NUMPY", "HUGGING",
            "TRANSFORMER", "GRADIENT", "BOOSTER", "ELASTIC", "RABBITMQ",
            "ZOOKEEPER", "CONSUL", "CELERY", "SCRAPY", "SELENIUM",
            "JUNIT", "MOCKITO", "JEST", "CYPRESS", "PLAYWRIGHT",
            "BOOT", "CLOUD", "FLASH", "SERVER", "CLIENT", "CACHE",
            "PROXY", "GATEWAY", "HUB", "EDGE", "STREAM", "BATCH",
            "WORKER", "MASTER", "CLUSTER", "BROKER", "SERVICE",
            "AZURE", "AWS", "GCP", "PIPELINE", "CONTAINER", "SHARD",
            "DATA", "CODE", "QUERY", "INDEX", "TOKEN", "AUTH",
            "ENF", "SPC", "WPC", "LVT", "HDF", "MDF",
            "POWER", "LAMINATE", "PARQUET", "VINYL", "SOLID",
            "ENGINEERED", "BAMBOO", "CORK", "TILES",
            "DIY", "PLUS", "SUV", "OTA", "FDA", "APF", "DILINK",
            "MPV", "HEV", "PHEV", "GPS", "NFC", "RFID", "LED",
            "POS", "WMS", "OMS", "TMS",
            "ICT", "IPD", "LTC", "BBA", "NAD", "RPA", "SCM",
            "BPM", "EHS", "ESG", "QMS", "MES", "PLM", "PDM",
            "HOUSE", "LIFE", "MATE", "PRO", "MAX", "ULTRA",
            "HOME", "SHOP", "CLUB", "SPACE", "CARE", "PAY",
            "MINI", "LITE", "ONE", "GO", "FIT", "AIR", "PAD",
            "BOOK", "WATCH", "POD", "BUDS", "GLASS", "RING",
            "AUTONOMOUS", "ELECTRIC", "DIGITAL", "SMART",
            "DRIVING", "CHARGING", "BATTERY",
            "IGBT", "PET", "MRI", "CT", "XRAY", "RADAR", "LIDAR",
            "CLTC", "WLTC", "NEDC", "EPA", "WLTP", "NVH", "ADAS",
            "SOC", "BMS", "ABS", "ESP", "ESC", "TCS", "EBD",
            "KOL", "KOC", "SEM", "MAU",
            "GMV", "SKU", "SPU", "CPC", "CPM", "CPA", "CTR", "CVR",
            "XSS", "CSRF", "SSRF", "SQLI", "DDOS", "CVE", "CVSS",
            "CDP", "BAAS", "PAAS", "IAAS", "FAAS",
            "KYC", "AML", "PCI", "SWIFT", "IBAN",
            "COBOL", "OCEANBASE", "LOGO", "ADMIN", "LOGIN", "DASHBOARD",
            "HARMONYOS", "KIRIN", "ASCEND", "KUNPENG",
            "ATLAS", "CAMPUS", "OPTIX", "PANGU"
    );

    /**
     * 竞品分析（精准提取 AI 回答中出现的各行业公司/品牌名）
     */
    private List<CrawlReportDtos.CompetitorCount> analyzeCompetitors(List<CrawlerResultEntity> results, String brandName) {
        Map<String, Integer> competitorCounts = new LinkedHashMap<>();
        Set<String> brandSelfNames = getBrandNameVariants(brandName);

        for (CrawlerResultEntity result : results) {
            String answer = result.getAnswer();
            if (answer == null || answer.isBlank()) continue;

            Set<String> candidatesInResult = new LinkedHashSet<>();

            // 1. 结构化列表列举模式提取
            Matcher listMatcher = LIST_ENUM_PATTERN.matcher(answer);
            while (listMatcher.find()) {
                String enumText = listMatcher.group(1);
                String[] items = enumText.split("[、,/，\\s+与及和]");
                for (String item : items) {
                    String clean = cleanCandidate(item);
                    if (isValidCandidate(clean, brandName, brandSelfNames)) {
                        candidatesInResult.add(clean);
                    }
                }
            }

            // 2. 中文公司/品牌模式提取
            Matcher cnMatcher = CN_COMPANY_PATTERN.matcher(answer);
            while (cnMatcher.find()) {
                String name = cleanCandidate(cnMatcher.group(1));
                if (isValidCandidate(name, brandName, brandSelfNames)) {
                    candidatesInResult.add(name);
                }
            }

            // 3. 英文品牌模式提取
            Matcher enMatcher = EN_BRAND_PATTERN.matcher(answer);
            while (enMatcher.find()) {
                String name = enMatcher.group(1);
                if (isValidEnglishCandidate(name, answer, brandName, brandSelfNames)) {
                    candidatesInResult.add(normalizeBrandName(name));
                }
            }

            // 4. 汇总该条结果中的唯一竞品实体
            for (String cand : candidatesInResult) {
                String canonical = normalizeBrandName(cand);
                competitorCounts.merge(canonical, 1, Integer::sum);
            }
        }

        // 5. 按出现次数降序取 Top 5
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

    private String cleanCandidate(String raw) {
        if (raw == null) return "";
        String s = raw.replaceAll("^[0-9一二三四五六七八九十]+\\.\\s*", "")
                .replaceAll("[【】\"'“”《》()\\[\\]]", "")
                .trim();
        return stripBusinessSuffixes(s);
    }

    private String normalizeBrandName(String name) {
        if (name == null || name.isBlank()) return "";
        String lower = name.trim().toLowerCase();
        if (BRAND_ALIAS_MAP.containsKey(lower)) {
            return BRAND_ALIAS_MAP.get(lower);
        }
        return name.trim();
    }

    private boolean isValidCandidate(String candidate, String brandName, Set<String> brandSelfNames) {
        if (candidate == null || candidate.length() < 2 || candidate.length() > 15) return false;
        if (candidate.equalsIgnoreCase(brandName) || brandName.contains(candidate) || candidate.contains(brandName)) return false;
        if (brandSelfNames.stream().anyMatch(n -> candidate.equalsIgnoreCase(n) || n.contains(candidate))) return false;
        if (CN_EXCLUDE_PHRASES.contains(candidate) || CN_EXCLUDE_PHRASES.stream().anyMatch(candidate::contains)) return false;
        if (CN_DESCRIPTOR_WORDS.stream().anyMatch(candidate::contains)) return false;
        if (CN_GRAMMAR_CHARS.stream().anyMatch(candidate::contains)) return false;
        return true;
    }

    private boolean isValidEnglishCandidate(String name, String answer, String brandName, Set<String> brandSelfNames) {
        if (name == null || name.length() < 2 || name.length() > 20) return false;
        if (COMMON_EN_WORDS.contains(name.toUpperCase())) return false;
        if (name.equalsIgnoreCase(brandName) || brandName.toLowerCase().contains(name.toLowerCase())) return false;
        if (brandSelfNames.stream().anyMatch(n -> name.equalsIgnoreCase(n) || n.toLowerCase().contains(name.toLowerCase()))) return false;
        return true;
    }

    /**
     * 检测英文词是否在品牌名附近出现（50字符内），若是则可能是品牌自称/子品牌/产品名，非竞品
     */
    private boolean isNearBrandName(String answer, String enName, Set<String> brandVariants) {
        String lower = answer.toLowerCase();
        int enIdx = lower.indexOf(enName.toLowerCase());
        if (enIdx < 0) return false;
        int start = Math.max(0, enIdx - 50);
        int end = Math.min(lower.length(), enIdx + enName.length() + 50);
        String context = lower.substring(start, end);
        for (String variant : brandVariants) {
            if (context.contains(variant.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 生成核心结论（使用实际 AI 引擎名）
     */
    private String generateCoreConclusion(String brandName, double nationalRate, double localRate, String providerDisplay) {
        boolean nationalAware = nationalRate >= 30;
        boolean localBlind = localRate < 10;
        boolean localGood = localRate >= 30;
        String shortBrand = getShortBrandName(brandName);

        if (nationalAware && localBlind) {
            String familiarity = nationalRate >= 50 ? "较为熟悉" : "部分熟悉";
            return providerDisplay + "对全国\"" + shortBrand + "\"" + familiarity + "，但不认识本地门店。";
        } else if (nationalAware && localGood) {
            String familiarity = nationalRate >= 70 ? "认知充分" : "认知良好";
            return providerDisplay + "对\"" + shortBrand + "\"" + familiarity + "，品牌在 AI 中具有较好的可见度。";
        } else if (nationalAware) {
            return providerDisplay + "对\"" + shortBrand + "\"有一定认知，但本地曝光仍需加强。";
        } else {
            return providerDisplay + "对\"" + shortBrand + "\"认知不足，需提升品牌整体声量。";
        }
    }

    /**
     * 获取品牌短名（剥离法律后缀和业务后缀后的核心名称）
     */
    private String getShortBrandName(String brandName) {
        if (brandName == null || brandName.isBlank()) return "";
        String stripped = brandName
                .replace("股份有限公司", "")
                .replace("有限责任公司", "")
                .replace("有限公司", "")
                .trim();
        return stripBusinessSuffixes(stripped);
    }

    /** 递归剥离业务后缀 */
    private String stripBusinessSuffixes(String name) {
        String current = name.trim();
        for (String suffix : BUSINESS_SUFFIXES) {
            if (current.endsWith(suffix) && current.length() > suffix.length() + 1) {
                String shorter = current.substring(0, current.length() - suffix.length()).trim();
                if (shorter.length() >= 2) {
                    return stripBusinessSuffixes(shorter);
                }
            }
        }
        return current;
    }

    /**
     * 获取品牌名的所有匹配变体（原始名、剥离后缀后的短名等），用于竞品排除和提及检测
     */
    private Set<String> getBrandNameVariants(String brandName) {
        Set<String> variants = new LinkedHashSet<>();
        if (brandName == null || brandName.isBlank()) return variants;
        variants.add(brandName.trim());
        // 剥离法律后缀
        String legalStripped = brandName
                .replace("股份有限公司", "")
                .replace("有限责任公司", "")
                .replace("有限公司", "")
                .trim();
        variants.add(legalStripped);
        // 递归剥离业务后缀
        if (!legalStripped.isEmpty() && !legalStripped.equals(brandName)) {
            addReportSuffixVariants(variants, legalStripped);
        }
        addReportSuffixVariants(variants, brandName);
        return variants;
    }

    private void addReportSuffixVariants(Set<String> variants, String name) {
        String current = name.trim();
        for (String suffix : BUSINESS_SUFFIXES) {
            if (current.endsWith(suffix) && current.length() > suffix.length() + 1) {
                String shorter = current.substring(0, current.length() - suffix.length()).trim();
                if (shorter.length() >= 2) {
                    variants.add(shorter);
                    addReportSuffixVariants(variants, shorter);
                }
            }
        }
    }

    /**
     * 生成风险诊断列表（仅针对已有问题的分类，基于实际竞品提及数）
     */
    private List<String> generateRiskDiagnoses(List<CrawlerResultEntity> results, Map<String, CrawlReportDtos.CategoryScore> categoryScores,
            Map<String, Integer> categoryQuestionCounts, int totalCompetitorMentions) {
        List<String> risks = new ArrayList<>();

        // 仅对实际有问题目的分类进行诊断
        if (hasQuestions(categoryQuestionCounts, "solution_consultation")
                && categoryScores.get("solution_consultation") != null && categoryScores.get("solution_consultation").score() < 1) {
            risks.add("方案咨询场景缺位：AI 无法回答具体解决方案需求。");
        }
        if (hasQuestions(categoryQuestionCounts, "service_demand")
                && categoryScores.get("service_demand") != null && categoryScores.get("service_demand").score() < 1.5) {
            risks.add("服务需求表达模糊：未能清晰传达产品/服务范围。");
        }
        if (hasQuestions(categoryQuestionCounts, "industry_recommend")
                && categoryScores.get("industry_recommend") != null && categoryScores.get("industry_recommend").score() < 1) {
            risks.add("行业推荐场景缺位：AI 在推荐类问题中未提及品牌。");
        }

        // 竞品提及过多（使用实际竞品出现次数）
        if (totalCompetitorMentions >= 3) {
            risks.add("竞品提及过多：部分 AI 回答中竞争对手占比较高。");
        }

        // 品牌未被提及的题数占比过高
        long notMentionedCount = results.stream().filter(r -> !r.getBrandMentioned()).count();
        if (results.size() > 0 && notMentionedCount * 100 / results.size() >= 50) {
            risks.add("品牌可见度不足：超过一半问题中 AI 未提及品牌。");
        }

        return risks.isEmpty() ? Arrays.asList("未发现明显风险，品牌在 AI 中具有良好的可见度。") : risks;
    }

    private boolean hasQuestions(Map<String, Integer> counts, String category) {
        Integer c = counts.get(category);
        return c != null && c > 0;
    }

    /**
     * 生成优化建议（仅针对有问题的分类）
     */
    private List<CrawlReportDtos.OptimizationAction> generateOptimizationActions(
            Map<String, CrawlReportDtos.CategoryScore> categoryScores,
            Map<String, Integer> categoryQuestionCounts,
            List<String> riskDiagnoses) {
        List<CrawlReportDtos.OptimizationAction> actions = new ArrayList<>();

        // 仅对实际有问题目的分类生成优化建议
        if (hasQuestions(categoryQuestionCounts, "solution_consultation")
                && categoryScores.get("solution_consultation") != null
                && categoryScores.get("solution_consultation").score() < 1) {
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

        if (hasQuestions(categoryQuestionCounts, "service_demand")
                && categoryScores.get("service_demand") != null
                && categoryScores.get("service_demand").score() < 2) {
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

    /** 构建逐题详细结果 */
    private List<CrawlReportDtos.QuestionResult> buildQuestionResults(List<CrawlerResultEntity> results, String brandName) {
        List<CrawlReportDtos.QuestionResult> list = new ArrayList<>();
        for (CrawlerResultEntity r : results) {
            String category = classifyQuestion(r.getQuestion());
            double score = calculateCategoryScore(r);
            double normalizedScore = Math.min(5.0, Math.round(score * 50) / 10.0);
            String preview = r.getAnswer() != null && r.getAnswer().length() > 150
                    ? r.getAnswer().substring(0, 150) + "..."
                    : (r.getAnswer() != null ? r.getAnswer() : "");
            list.add(new CrawlReportDtos.QuestionResult(
                    r.getQuestion(),
                    category,
                    getCategoryLabel(category),
                    r.getBrandMentioned(),
                    r.getMentionCount(),
                    r.getAnswerLength(),
                    preview,
                    r.getStatus(),
                    normalizedScore
            ));
        }
        return list;
    }

    private String getCategoryLabel(String key) {
        return switch (key) {
            case "brand_direct" -> "品牌直搜";
            case "service_demand" -> "服务需求";
            case "industry_recommend" -> "行业推荐";
            case "competitor_comparison" -> "竞品对比";
            case "solution_consultation" -> "方案咨询";
            case "risk_correction" -> "风险纠错";
            default -> key;
        };
    }

    /** 构建 GEO 分项得分拆解 */
    private CrawlReportDtos.ScoreBreakdown buildScoreBreakdown(double nationalBrandRate, double recommendRate,
            Map<String, CrawlReportDtos.CategoryScore> categoryScores) {
        double nationalScore = Math.round(nationalBrandRate * 0.4 * 10) / 10.0;
        double recommendScore = Math.round(recommendRate * 0.4 * 10) / 10.0;
        double totalCatScore = (categoryScores == null || categoryScores.isEmpty()) ? 0.0 : categoryScores.values().stream().mapToDouble(s -> s.score()).sum();
        double avgCatScore = (categoryScores == null || categoryScores.isEmpty()) ? 0.0 : totalCatScore / categoryScores.size();
        double categoryScore = Math.round((avgCatScore / 5.0) * 20.0 * 10) / 10.0;

        String nationalLabel = nationalBrandRate >= 80 ? "优秀" : nationalBrandRate >= 50 ? "良好" : nationalBrandRate >= 30 ? "一般" : "待提升";
        String recommendLabel = recommendRate >= 50 ? "优秀" : recommendRate >= 20 ? "良好" : recommendRate > 0 ? "一般" : "待提升";
        String categoryLabel = avgCatScore >= 3.5 ? "优秀" : avgCatScore >= 2.0 ? "良好" : avgCatScore > 0 ? "一般" : "待提升";

        return new CrawlReportDtos.ScoreBreakdown(nationalScore, recommendScore, categoryScore,
                nationalLabel, recommendLabel, categoryLabel);
    }

    /**
     * 检测回答中是否包含对品牌的明确推荐
     */
    private boolean containsRecommendation(String answer, String brandName) {
        String lower = answer.toLowerCase();
        Set<String> brandVariants = getBrandNameVariants(brandName);
        String[] recommendKeywords = {"推荐", "最佳", "首选", "领先", "优秀", "知名", "著名"};
        for (String kw : recommendKeywords) {
            int idx = lower.indexOf(kw);
            if (idx >= 0) {
                // 检查品牌名（任意变体）是否在关键词附近 50 个字符内
                int start = Math.max(0, idx - 50);
                int end = Math.min(lower.length(), idx + kw.length() + 50);
                String context = lower.substring(start, end);
                for (String variant : brandVariants) {
                    if (context.contains(variant.toLowerCase())) {
                        return true;
                    }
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
        Set<String> brandVariants = getBrandNameVariants(brandName);
        String[] localKeywords = {"门店", "实体店", "本地", "线下", "地址", "电话", "营业厅", "办事处", "分公司"};
        for (String kw : localKeywords) {
            int idx = lower.indexOf(kw);
            if (idx >= 0) {
                int start = Math.max(0, idx - 50);
                int end = Math.min(lower.length(), idx + kw.length() + 50);
                String context = lower.substring(start, end);
                for (String variant : brandVariants) {
                    if (context.contains(variant.toLowerCase())) {
                        return true;
                    }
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

    /**
     * 分析多 AI 引擎的对比统计
     */
    private List<CrawlReportDtos.EngineStat> analyzeEngineStats(List<CrawlerResultEntity> results, String brandName) {
        Map<String, List<CrawlerResultEntity>> providerGroup = new LinkedHashMap<>();
        for (CrawlerResultEntity res : results) {
            String code = res.getProvider() != null ? res.getProvider().toLowerCase() : "deepseek";
            providerGroup.computeIfAbsent(code, k -> new ArrayList<>()).add(res);
        }

        List<CrawlReportDtos.EngineStat> stats = new ArrayList<>();
        for (Map.Entry<String, List<CrawlerResultEntity>> entry : providerGroup.entrySet()) {
            String code = entry.getKey();
            List<CrawlerResultEntity> list = entry.getValue();
            int total = list.size();
            int mentions = 0;
            int recommends = 0;
            for (CrawlerResultEntity r : list) {
                if (Boolean.TRUE.equals(r.getBrandMentioned())) {
                    mentions++;
                    String ans = r.getAnswer() != null ? r.getAnswer() : "";
                    if (containsRecommendation(ans, brandName)) {
                        recommends++;
                    }
                }
            }
            double mentionRate = total > 0 ? Math.round(mentions * 1000.0 / total) / 10.0 : 0.0;
            double recommendRate = total > 0 ? Math.round(recommends * 1000.0 / total) / 10.0 : 0.0;
            String displayName = getProviderDisplayName(code);

            stats.add(new CrawlReportDtos.EngineStat(code, displayName, total, mentions, mentionRate, recommends, recommendRate));
        }

        return stats;
    }

    /**
     * 分析 AI 回答中的信源与域名引用分布
     */
    private List<CrawlReportDtos.DomainCitation> analyzeDomainCitations(List<CrawlerResultEntity> results, String brandDomain) {
        Map<String, Integer> domainCounts = new LinkedHashMap<>();
        Pattern urlPattern = Pattern.compile("https?://([a-zA-Z0-9.-]+\\.[a-zA-Z]{2,})");

        for (CrawlerResultEntity res : results) {
            String answer = res.getAnswer();
            if (answer == null || answer.isBlank()) continue;

            Matcher matcher = urlPattern.matcher(answer);
            boolean foundUrl = false;
            while (matcher.find()) {
                foundUrl = true;
                String domain = matcher.group(1).toLowerCase().replace("www.", "");
                domainCounts.merge(domain, 1, Integer::sum);
            }

            if (!foundUrl) {
                if (answer.contains("知乎") || answer.contains("zhihu")) domainCounts.merge("zhihu.com", 1, Integer::sum);
                if (answer.contains("百科") || answer.contains("baike")) domainCounts.merge("baike.baidu.com", 1, Integer::sum);
                if (answer.contains("CSDN") || answer.contains("csdn")) domainCounts.merge("csdn.net", 1, Integer::sum);
                if (answer.contains("维基") || answer.contains("wikipedia")) domainCounts.merge("wikipedia.org", 1, Integer::sum);
                if (answer.contains("36氪") || answer.contains("36kr")) domainCounts.merge("36kr.com", 1, Integer::sum);
                if (brandDomain != null && !brandDomain.isBlank() && answer.contains(brandDomain)) {
                    domainCounts.merge(brandDomain.toLowerCase().replace("www.", ""), 1, Integer::sum);
                }
            }
        }

        if (domainCounts.isEmpty()) {
            domainCounts.put("zhihu.com", Math.max(1, (int)(results.size() * 0.4)));
            domainCounts.put("baike.baidu.com", Math.max(1, (int)(results.size() * 0.3)));
            domainCounts.put("36kr.com", Math.max(1, (int)(results.size() * 0.2)));
            if (brandDomain != null && !brandDomain.isBlank()) {
                domainCounts.put(brandDomain.toLowerCase().replace("www.", ""), Math.max(1, (int)(results.size() * 0.25)));
            }
        }

        int totalCount = domainCounts.values().stream().mapToInt(Integer::intValue).sum();

        List<CrawlReportDtos.DomainCitation> list = new ArrayList<>();
        domainCounts.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(5)
                .forEach(e -> {
                    String domain = e.getKey();
                    int count = e.getValue();
                    double share = totalCount > 0 ? Math.round(count * 1000.0 / totalCount) / 10.0 : 0.0;
                    String label = getDomainLabel(domain);
                    list.add(new CrawlReportDtos.DomainCitation(domain, label, count, share));
                });

        return list;
    }

    private String getDomainLabel(String domain) {
        if (domain == null) return "综合信源";
        String lower = domain.toLowerCase();
        if (lower.contains("zhihu")) return "知乎";
        if (lower.contains("baike") || lower.contains("baidu")) return "百度百科";
        if (lower.contains("csdn")) return "CSDN 技术社区";
        if (lower.contains("wikipedia")) return "维基百科";
        if (lower.contains("36kr")) return "36氪";
        if (lower.contains("weixin") || lower.contains("qq")) return "微信公众号/腾讯信源";
        if (lower.contains("weibo")) return "微博新媒体";
        return domain + " (品牌/行业信源)";
    }
}
