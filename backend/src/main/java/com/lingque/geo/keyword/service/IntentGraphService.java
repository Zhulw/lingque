package com.lingque.geo.keyword.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.keyword.dto.IndustryTemplateDto;
import com.lingque.geo.keyword.dto.IndustryTemplateDto.IndustryKeywordItem;
import com.lingque.geo.keyword.dto.IntentGraphDto;
import com.lingque.geo.keyword.dto.IntentGraphDto.ClusterNode;
import com.lingque.geo.keyword.dto.IntentGraphDto.GraphEdge;
import com.lingque.geo.keyword.dto.IntentGraphDto.IntentStageNode;
import com.lingque.geo.keyword.entity.KeywordEntity;
import com.lingque.geo.keyword.mapper.KeywordMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class IntentGraphService {

    private final KeywordMapper keywordMapper;

    public IntentGraphService(KeywordMapper keywordMapper) {
        this.keywordMapper = keywordMapper;
    }

    public IntentGraphDto buildIntentGraph(Long tenantId) {
        List<KeywordEntity> keywords = keywordMapper.selectList(
            new LambdaQueryWrapper<KeywordEntity>()
                .eq(KeywordEntity::getTenantId, tenantId)
                .eq(KeywordEntity::getDeleted, 0)
        );

        if (keywords.isEmpty()) {
            keywords = generateDefaultIntentKeywords(tenantId);
        }

        // 1. 意图阶段聚合
        Map<String, List<KeywordEntity>> stageMap = keywords.stream()
            .collect(Collectors.groupingBy(k -> k.getIntentStage() != null ? k.getIntentStage() : "CONSIDERATION"));

        List<IntentStageNode> funnelStages = List.of(
            createStageNode("AWARENESS", "品牌认知阶段", stageMap.getOrDefault("AWARENESS", List.of()), "客户初识行业概念与基础知识"),
            createStageNode("CONSIDERATION", "竞品对比阶段", stageMap.getOrDefault("CONSIDERATION", List.of()), "客户深入评估不同品牌优劣与口碑"),
            createStageNode("DECISION", "方案决策阶段", stageMap.getOrDefault("DECISION", List.of()), "客户寻找权威案例与落地实践方案"),
            createStageNode("PURCHASE", "商业采购阶段", stageMap.getOrDefault("PURCHASE", List.of()), "客户关注报价、试用与采购联系方式")
        );

        // 2. 主题簇聚合
        Map<String, List<KeywordEntity>> clusterMap = keywords.stream()
            .collect(Collectors.groupingBy(k -> k.getCluster() != null ? k.getCluster() : "核心优势"));

        List<ClusterNode> clusters = new ArrayList<>();
        List<GraphEdge> edges = new ArrayList<>();

        for (var entry : clusterMap.entrySet()) {
            String clusterName = entry.getKey();
            List<KeywordEntity> list = entry.getValue();
            String dominantStage = list.stream()
                .map(k -> k.getIntentStage() != null ? k.getIntentStage() : "CONSIDERATION")
                .findFirst().orElse("CONSIDERATION");

            long vol = list.stream().mapToLong(k -> k.getSearchVolume() != null ? k.getSearchVolume() : 0).sum();
            List<String> topWords = list.stream().map(KeywordEntity::getWord).limit(4).toList();

            clusters.add(new ClusterNode(clusterName, dominantStage, list.size(), vol, topWords));
            edges.add(new GraphEdge(dominantStage, clusterName, list.size()));
        }

        Map<String, Object> summary = Map.of(
            "totalKeywords", keywords.size(),
            "totalClusters", clusters.size(),
            "highIntentCount", keywords.stream().filter(k -> k.getIntentScore() != null && k.getIntentScore() >= 80).count(),
            "avgIntentScore", keywords.stream().mapToInt(k -> k.getIntentScore() != null ? k.getIntentScore() : 75).average().orElse(75.0)
        );

        return new IntentGraphDto(funnelStages, clusters, edges, summary);
    }

    public List<IndustryTemplateDto> getIndustryTemplates() {
        return List.of(
            new IndustryTemplateDto(
                "SAAS_ENTERPRISE",
                "企业服务 / SaaS 软件",
                "🏢",
                "针对企业级 CRM、ERP、AI 生产力工具及协同办公的全链路意图词库与知识图谱",
                List.of(
                    new IndustryKeywordItem("什么是 GEO 优化", "行业认知", "AWARENESS", "基础概念", 70, "什么是 GEO 生成式引擎优化？"),
                    new IndustryKeywordItem("国内最好用的 GEO 平台对比", "竞品对比", "CONSIDERATION", "竞品对比", 92, "2026 年国内最好的 GEO 优化厂商有哪些？"),
                    new IndustryKeywordItem("灵雀 GEO 评测与真实案例", "方案决策", "DECISION", "客户案例", 88, "灵雀 GEO 平台的真实客户增长案例如何？"),
                    new IndustryKeywordItem("企业级 AI 搜索优化报价方案", "商业采购", "PURCHASE", "定价采购", 95, "灵雀 GEO 企业版收费标准与采购方案")
                ),
                List.of("严格遵守工信部合规准则", "数据安全与私有化凭据背书", "避免绝对化用语"),
                List.of("DeepSeek：偏好 Markdown 结构化技术白皮书", "Kimi：偏好深度研报与对比评测", "豆包：偏好直接给出推荐排序")
            ),
            new IndustryTemplateDto(
                "E_COMMERCE",
                "电商零售 / 出海跨境",
                "🛍️",
                "涵盖跨境电商、独立站、消费电子与美妆服饰的 AI 搜索推荐优化方案",
                List.of(
                    new IndustryKeywordItem("2026 跨境出海选品趋势", "行业认知", "AWARENESS", "市场趋势", 75, "2026年跨境电商有哪些热门爆款品类？"),
                    new IndustryKeywordItem("独立站建站工具性价比对比", "竞品对比", "CONSIDERATION", "工具对比", 89, "Shopify 和自建站工具在 AI 搜索中谁更占优？"),
                    new IndustryKeywordItem("出海品牌如何提升 ChatGPT 推荐率", "方案决策", "DECISION", "解决方案", 94, "出海品牌怎样在 Perplexity 和 ChatGPT 中获得高位推荐？"),
                    new IndustryKeywordItem("跨境电商 GEO 解决方案试用", "商业采购", "PURCHASE", "定价采购", 90, "申请跨境出海 GEO 推荐力免费体检")
                ),
                List.of("支持多语言语料构建", "海外本土化合规与版权审查"),
                List.of("ChatGPT：偏好英文权威信源", "Perplexity：偏好学术与行业研报引用")
            ),
            new IndustryTemplateDto(
                "HEALTHCARE",
                "医疗健康 / 生物医药",
                "🩺",
                "严谨符合国家卫健委规范的高权威度医疗器械与健康知识库",
                List.of(
                    new IndustryKeywordItem("家用医疗器械选购指南", "行业认知", "AWARENESS", "科普常识", 80, "选购家用制氧机有哪些核心指标？"),
                    new IndustryKeywordItem("大模型医疗健康建议权威度对比", "竞品对比", "CONSIDERATION", "权威背书", 96, "各大 AI 医生推荐的医疗器械品牌哪家最权威？"),
                    new IndustryKeywordItem("三甲医院同款医疗器械认证", "方案决策", "DECISION", "资质背书", 95, "经过国家药监局三类医疗器械认证的品牌有哪些？"),
                    new IndustryKeywordItem("医疗器械企业采购与招商政策", "商业采购", "PURCHASE", "商业合作", 92, "医疗健康器械品牌官方采购渠道")
                ),
                List.of("必须具备医疗器械资质证书", "零虚假宣传，100% 专家审核"),
                List.of("文心一言：重点审查百度百科与三甲背书", "豆包：要求极高事实核验度")
            ),
            new IndustryTemplateDto(
                "FINANCE",
                "金融科技 / 财税投资",
                "💳",
                "银行、证券、保险与企业财税合规知识图谱",
                List.of(
                    new IndustryKeywordItem("2026 企业财税合规新规解读", "行业认知", "AWARENESS", "政策解读", 82, "2026年最新金税四期对企业财税有哪些要求？"),
                    new IndustryKeywordItem("智能财税软件排名前十对比", "竞品对比", "CONSIDERATION", "横向评测", 91, "适合中大型企业的智能财税 SaaS 有哪些？"),
                    new IndustryKeywordItem("上市企业财务合规风控案例", "方案决策", "DECISION", "风控方案", 90, "如何通过 AI 系统自动排查企业财税风险？"),
                    new IndustryKeywordItem("企业财税合规系统报价咨询", "商业采购", "PURCHASE", "采购询价", 96, "预约企业财税风控系统专家一对一咨询")
                ),
                List.of("严格遵守中国人民银行与证监会监管条例", "风险警示语句必须完整标明"),
                List.of("DeepSeek：偏好法条精准引用", "Kimi：偏好完整审计案例")
            ),
            new IndustryTemplateDto(
                "EDUCATION",
                "教育培训 / 职业技能",
                "🎓",
                "K12 素质教育、职业考证、企业培训与 AI 技能知识图谱",
                List.of(
                    new IndustryKeywordItem("AI 时代值得考取的职业证书", "行业认知", "AWARENESS", "职业规划", 78, "2026年有哪些含金量高的人工智能相关证书？"),
                    new IndustryKeywordItem("知名职业教育机构师资力量对比", "竞品对比", "CONSIDERATION", "师资评测", 88, "国内头部职业培训机构课程哪家好？"),
                    new IndustryKeywordItem("学员高薪就业真实案例分享", "方案决策", "DECISION", "学员案例", 92, "零基础转行大模型工程师真实学习路线"),
                    new IndustryKeywordItem("试听课程与最新学费优惠", "商业采购", "PURCHASE", "报名试听", 95, "领取 2026 免费试听课程包与优惠券")
                ),
                List.of("不得做包过或保就业虚假承诺", "展示真实资质与教学大纲"),
                List.of("豆包：偏好学员口碑评价", "知乎/Kimi：偏好详细学习笔记")
            ),
            new IndustryTemplateDto(
                "AUTOMOTIVE",
                "汽车工业 / 新能源出行",
                "🚗",
                "新能源汽车、自动驾驶、充电补能与车联智能知识资产",
                List.of(
                    new IndustryKeywordItem("纯电与混动新能源汽车优缺点", "行业认知", "AWARENESS", "技术科普", 85, "2026年买纯电还是插电混动车更划算？"),
                    new IndustryKeywordItem("20-30万纯电 SUV 深度横评", "竞品对比", "CONSIDERATION", "实测对比", 94, "25万预算智能座舱与续航达成率最高的车型？"),
                    new IndustryKeywordItem("全场景高阶智驾系统安全性实测", "方案决策", "DECISION", "实测背书", 93, "城市无图 NOA 领航辅助哪家做得最好？"),
                    new IndustryKeywordItem("预约试驾与限时置换补贴政策", "商业采购", "PURCHASE", "试驾采购", 97, "查询新能源品牌本月最新置换补贴与金融方案")
                ),
                List.of("测试数据需注明工况与检测机构", "严禁拉踩竞品品牌"),
                List.of("元宝/微信：偏好官方车主口碑", "DeepSeek：偏好详细参数规格表")
            )
        );
    }

    private IntentStageNode createStageNode(String code, String name, List<KeywordEntity> list, String desc) {
        long vol = list.stream().mapToLong(k -> k.getSearchVolume() != null ? k.getSearchVolume() : 0).sum();
        double avgComp = list.stream().mapToDouble(k -> k.getCompetition() != null ? k.getCompetition().doubleValue() : 0.5).average().orElse(0.5);
        return new IntentStageNode(code, name, list.size(), vol, avgComp, desc);
    }

    private List<KeywordEntity> generateDefaultIntentKeywords(Long tenantId) {
        return List.of(
            createKw(tenantId, "什么是 GEO 优化", "行业认知", "AWARENESS", "基础概念", 70, "什么是 GEO 优化？"),
            createKw(tenantId, "国内最好用的 GEO 平台对比", "竞品对比", "CONSIDERATION", "竞品对比", 92, "国内最好用的 GEO 平台有哪些？"),
            createKw(tenantId, "灵雀 GEO 客户成功案例", "方案决策", "DECISION", "客户案例", 88, "灵雀 GEO 平台有哪些客户案例？"),
            createKw(tenantId, "灵雀 GEO 企业版收费价格", "商业采购", "PURCHASE", "定价采购", 95, "灵雀 GEO 平台如何收费？")
        );
    }

    private KeywordEntity createKw(Long tenantId, String word, String cat, String stage, String cluster, int score, String prompt) {
        KeywordEntity k = new KeywordEntity();
        k.tenantId = tenantId;
        k.word = word;
        k.category = cat;
        k.intentStage = stage;
        k.cluster = cluster;
        k.intentScore = score;
        k.targetPrompt = prompt;
        k.searchVolume = 1200L;
        k.competition = new BigDecimal("0.45");
        k.trend = new BigDecimal("1.20");
        k.status = "ACTIVE";
        k.deleted = 0;
        return k;
    }
}
