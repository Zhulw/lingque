package com.lingque.geo.automation.executor;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.automation.entity.AutomationEntity;
import com.lingque.geo.automation.entity.AutomationRunEntity;
import com.lingque.geo.automation.mapper.AutomationMapper;
import com.lingque.geo.automation.mapper.AutomationRunMapper;
import com.lingque.geo.content.generation.service.ContentGenerationService;
import com.lingque.geo.media.MediaService;
import com.lingque.geo.media.dto.MediaOutletCreateRequest;
import com.lingque.geo.monitoring.MonitoringService;
import com.lingque.geo.monitoring.entity.MonitoringRecordEntity;
import com.lingque.geo.publishing.PublishingService;
import com.lingque.geo.publishing.dto.PublishingTaskCreateRequest;
import com.lingque.geo.supplier.MeijieheziClient;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AutomationExecutor {
    private static final Logger logger = LoggerFactory.getLogger(AutomationExecutor.class);

    private final AutomationMapper automationMapper;
    private final AutomationRunMapper automationRunMapper;
    private final PublishingService publishingService;
    private final MediaService mediaService;
    private final MonitoringService monitoringService;
    private final MeijieheziClient meijieheziClient;
    private final ContentGenerationService contentGenerationService;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;

    public AutomationExecutor(
            AutomationMapper automationMapper,
            AutomationRunMapper automationRunMapper,
            PublishingService publishingService,
            MediaService mediaService,
            MonitoringService monitoringService,
            MeijieheziClient meijieheziClient,
            ContentGenerationService contentGenerationService,
            ObjectMapper objectMapper,
            JdbcTemplate jdbcTemplate
    ) {
        this.automationMapper = automationMapper;
        this.automationRunMapper = automationRunMapper;
        this.publishingService = publishingService;
        this.mediaService = mediaService;
        this.monitoringService = monitoringService;
        this.meijieheziClient = meijieheziClient;
        this.contentGenerationService = contentGenerationService;
        this.objectMapper = objectMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public AutomationRunEntity execute(AutomationEntity automation) {
        logger.info("开始执行自动化任务: {}", automation.name);

        AutomationRunEntity run = new AutomationRunEntity();
        run.automationId = automation.id;
        run.tenantId = automation.tenantId;
        run.status = "RUNNING";
        run.startAt = OffsetDateTime.now();
        automationRunMapper.insert(run);

        try {
            String result = executeByType(automation);

            run.status = "SUCCESS";
            run.endAt = OffsetDateTime.now();
            run.duration = Duration.between(run.startAt, run.endAt).toMillis();
            run.result = result;

            automation.runCount = automation.runCount + 1;
            automation.successCount = automation.successCount + 1;
            automation.lastRunAt = run.endAt;
            automationMapper.updateById(automation);

        } catch (Exception e) {
            logger.error("自动化任务执行失败: {}", automation.name, e);

            run.status = "FAILED";
            run.endAt = OffsetDateTime.now();
            run.duration = Duration.between(run.startAt, run.endAt).toMillis();
            run.errorMessage = e.getMessage();

            automation.runCount = automation.runCount + 1;
            automation.failCount = automation.failCount + 1;
            automation.lastRunAt = run.endAt;
            automationMapper.updateById(automation);
        }

        automationRunMapper.updateById(run);
        return run;
    }

    private String executeByType(AutomationEntity automation) {
        String actionType = automation.actionType;
        if (actionType == null || actionType.isBlank()) {
            throw new RuntimeException("自动化任务类型为空");
        }

        switch (actionType.toUpperCase()) {
            case "PUBLISH":
                return executePublishAction(automation);
            case "PUBLISH_SITE":
                return executePublishSiteAction(automation);
            case "SYNC_MEDIA":
                return executeSyncMediaAction(automation);
            case "MONITOR":
                return executeMonitorAction(automation);
            case "REPORT":
                return executeReportAction(automation);
            case "OPTIMIZE":
                return executeOptimizeAction(automation);
            case "VERIFY":
                return executeVerifyAction(automation);
            default:
                throw new RuntimeException("未知的自动化任务类型: " + actionType);
        }
    }

    private String executePublishSiteAction(AutomationEntity automation) {
        Map<String, Object> config = parseConfig(automation.actionConfig);
        Object articleIdObj = config.get("articleId");
        if (articleIdObj == null) {
            throw new RuntimeException("发布到站内需要指定 articleId");
        }
        Long articleId = Long.valueOf(articleIdObj.toString());
        var response = contentGenerationService.publishSiteArticle(String.valueOf(articleId));
        return "文章已发布到站内: " + response.publicPath();
    }

    private String executePublishAction(AutomationEntity automation) {
        Map<String, Object> config = parseConfig(automation.actionConfig);

        PublishingTaskCreateRequest request = new PublishingTaskCreateRequest(
                config.get("articleId") != null ? Long.valueOf(config.get("articleId").toString()) : null,
                config.get("mediaOutletId") != null ? Long.valueOf(config.get("mediaOutletId").toString()) : null,
                config.get("title") != null ? config.get("title").toString() : "自动发布任务",
                config.get("content") != null ? config.get("content").toString() : null,
                config.get("price") != null ? new BigDecimal(config.get("price").toString()) : BigDecimal.ZERO
        );

        publishingService.create(request);

        return "发布任务已创建";
    }

    private String executeSyncMediaAction(AutomationEntity automation) {
        Map<String, Object> config = parseConfig(automation.actionConfig);
        String supplierCode = config.get("supplierCode") != null ? config.get("supplierCode").toString() : "meijiehezi";

        if ("meijiehezi".equals(supplierCode)) {
            return syncMediaFromMeijiehezi(config);
        }

        throw new RuntimeException("不支持的供应商: " + supplierCode);
    }

    private String syncMediaFromMeijiehezi(Map<String, Object> config) {
        try {
            Map<String, Object> params = new HashMap<>();
            if (config.get("category") != null) {
                params.put("category", config.get("category"));
            }
            if (config.get("page") != null) {
                params.put("page", config.get("page"));
            }
            if (config.get("pageSize") != null) {
                params.put("pageSize", config.get("pageSize"));
            }

            List<Map<String, Object>> mediaList = meijieheziClient.syncMediaList(params);

            int syncedCount = 0;
            for (Map<String, Object> item : mediaList) {
                try {
                    String code = item.get("code") != null ? item.get("code").toString() : null;
                    String name = item.get("name") != null ? item.get("name").toString() : null;

                    if (code == null || name == null) {
                        continue;
                    }

                    MediaOutletCreateRequest request = new MediaOutletCreateRequest(
                            code,
                            name,
                            null,
                            item.get("region") != null ? item.get("region").toString() : null,
                            item.get("tags") != null ? parseTagsList(item.get("tags")) : null,
                            item.get("platforms") != null ? parseTagsList(item.get("platforms")) : null,
                            item.get("price") != null ? new BigDecimal(item.get("price").toString()) : BigDecimal.ZERO,
                            item.get("deliveryTime") != null ? item.get("deliveryTime").toString() : null,
                            item.get("notes") != null ? item.get("notes").toString() : null,
                            item.get("isAvailable") != null ? Boolean.valueOf(item.get("isAvailable").toString()) : true,
                            item.get("supportsUrl") != null ? Boolean.valueOf(item.get("supportsUrl").toString()) : false,
                            item.get("supportsContact") != null ? Boolean.valueOf(item.get("supportsContact").toString()) : false,
                            item.get("supportsImage") != null ? Boolean.valueOf(item.get("supportsImage").toString()) : false,
                            item.get("isSelfMedia") != null ? Boolean.valueOf(item.get("isSelfMedia").toString()) : false,
                            "meijiehezi"
                    );

                    try {
                        mediaService.create(request);
                        syncedCount++;
                    } catch (Exception e) {
                        logger.warn("媒体已存在或创建失败: {}, 跳过", code);
                    }
                } catch (Exception e) {
                    logger.warn("同步单条媒体数据失败: {}", item, e);
                }
            }

            return "媒体同步完成，共同步 " + syncedCount + " 条媒体数据";
        } catch (Exception e) {
            logger.error("从媒介盒子同步媒体失败", e);
            throw new RuntimeException("媒体同步失败: " + e.getMessage(), e);
        }
    }

    private String executeMonitorAction(AutomationEntity automation) {
        Map<String, Object> config = parseConfig(automation.actionConfig);

        String platform = config.get("platform") != null ? config.get("platform").toString() : "通用";

        MonitoringRecordEntity record = new MonitoringRecordEntity();
        record.platform = platform;
        record.mentionRate = requiredDecimal(config, "mentionRate");
        record.recommendRate = requiredDecimal(config, "recommendRate");
        record.totalMentions = requiredInteger(config, "totalMentions");
        record.positiveMentions = requiredInteger(config, "positiveMentions");
        record.negativeMentions = requiredInteger(config, "negativeMentions");
        record.neutralMentions = requiredInteger(config, "neutralMentions");
        record.recordedAt = OffsetDateTime.now();

        monitoringService.create(record);

        return "监测记录已创建，平台: " + platform + "，提及率: " + record.mentionRate;
    }

    private String executeReportAction(AutomationEntity automation) {
        Map<String, Object> config = parseConfig(automation.actionConfig);

        String reportType = config.get("reportType") != null ? config.get("reportType").toString() : "DAILY";
        String period = config.get("period") != null ? config.get("period").toString() : "LAST_7_DAYS";

        Map<String, Object> summary = monitoringService.summary();

        StringBuilder report = new StringBuilder();
        report.append("【").append(reportType).append("监测报告】\n");
        report.append("统计周期: ").append(period).append("\n");
        report.append("生成时间: ").append(OffsetDateTime.now()).append("\n\n");
        report.append("AI 可见度监测数据:\n");
        report.append("  - 提及率: ").append(summary.get("mentionRate")).append("%\n");
        report.append("  - 推荐率: ").append(summary.get("recommendRate")).append("%\n");
        report.append("  - 监测平台: ").append(summary.get("platforms")).append("\n");

        String reportContent = report.toString();

        return reportContent;
    }

    private String executeOptimizeAction(AutomationEntity automation) {
        Map<String, Object> config = parseConfig(automation.actionConfig);

        String targetKeyword = config.get("keyword") != null ? config.get("keyword").toString() : "品牌优化";
        String issueType = config.get("issueType") != null ? config.get("issueType").toString() : "VISIBILITY_DROP";

        Map<String, String> suggestions = generateOptimizationSuggestions(targetKeyword, issueType);

        StringBuilder result = new StringBuilder();
        result.append("【优化建议生成完成】\n");
        result.append("目标关键词: ").append(targetKeyword).append("\n");
        result.append("问题类型: ").append(issueType).append("\n\n");
        result.append("优化建议:\n");
        suggestions.forEach((key, value) -> {
            result.append("  - ").append(key).append(": ").append(value).append("\n");
        });

        return result.toString();
    }

    private String executeVerifyAction(AutomationEntity automation) {
        Map<String, Object> config = parseConfig(automation.actionConfig);

        String articleId = config.get("articleId") != null ? config.get("articleId").toString() : null;
        String keyword = config.get("keyword") != null ? config.get("keyword").toString() : null;

        Map<String, Object> verification = verifyOptimizationEffect(automation.tenantId, articleId, keyword);

        StringBuilder result = new StringBuilder();
        result.append("【优化效果验证报告】\n");
        result.append("验证时间: ").append(OffsetDateTime.now()).append("\n");
        if (articleId != null) {
            result.append("关联文章ID: ").append(articleId).append("\n");
        }
        if (keyword != null) {
            result.append("目标关键词: ").append(keyword).append("\n");
        }
        result.append("\n验证结果:\n");
        verification.forEach((key, value) -> {
            result.append("  - ").append(key).append(": ").append(value).append("\n");
        });

        return result.toString();
    }

    private Map<String, String> generateOptimizationSuggestions(String keyword, String issueType) {
        Map<String, String> suggestions = new HashMap<>();

        switch (issueType.toUpperCase()) {
            case "VISIBILITY_DROP":
                suggestions.put("内容更新", "针对关键词「" + keyword + "」更新相关内容，增加新鲜度");
                suggestions.put("信源扩展", "拓展新的内容发布渠道，增加信源多样性");
                suggestions.put("关键词优化", "优化内容中「" + keyword + "」的使用频率和位置");
                suggestions.put("外链建设", "增加高质量外链，提升内容权威性");
                break;
            case "CITATION_LOST":
                suggestions.put("内容重建", "重新创建关于「" + keyword + "」的权威内容");
                suggestions.put("媒体发布", "在主流媒体平台发布品牌相关报道");
                suggestions.put("SEO优化", "优化内容的标题、描述和结构");
                break;
            case "COMPETITOR_SURGE":
                suggestions.put("差异化定位", "寻找与竞品的差异化卖点");
                suggestions.put("内容升级", "提升内容深度和权威性，超越竞品");
                suggestions.put("用户评价", "鼓励用户生成正面评价和反馈");
                break;
            case "CONTENT_HALLUCINATION":
                suggestions.put("事实核查", "验证AI生成内容的准确性");
                suggestions.put("权威背书", "获取第三方权威机构认证或引用");
                suggestions.put("内容澄清", "发布官方声明澄清误解");
                break;
            default:
                suggestions.put("通用建议", "定期更新内容，保持信息新鲜度");
                suggestions.put("关键词策略", "优化关键词布局和内容结构");
                suggestions.put("渠道拓展", "扩大内容分发渠道覆盖范围");
        }

        return suggestions;
    }

    private Map<String, Object> verifyOptimizationEffect(Long tenantId, String articleId, String keyword) {
        if (tenantId == null) throw new IllegalStateException("自动化任务缺少企业信息");
        StringBuilder sql = new StringBuilder("""
                SELECT overall_score, brand_mention_rate, geo_citation_score, risk_score, finished_at
                FROM article_recheck_run
                WHERE tenant_id = ? AND deleted = 0 AND status = 'completed'
                """);
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        if (articleId != null && !articleId.isBlank()) {
            try {
                args.add(Long.valueOf(articleId));
            } catch (NumberFormatException error) {
                throw new IllegalArgumentException("验证动作中的 articleId 格式不正确");
            }
            sql.append(" AND article_id = ?");
        }
        sql.append(" ORDER BY finished_at DESC NULLS LAST, created_at DESC LIMIT 2");
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), args.toArray());

        Map<String, Object> result = new java.util.LinkedHashMap<>();
        if (rows.isEmpty()) {
            result.put("验证状态", "暂无完成的真实回测");
            result.put("下一步", "请先发布文章并执行一次发布后回测");
            if (keyword != null && !keyword.isBlank()) result.put("目标关键词", keyword);
            return result;
        }

        Map<String, Object> latest = rows.getFirst();
        result.put("数据来源", "发布后 AI 回测");
        result.put("综合得分", metric(latest.get("overall_score")));
        result.put("品牌提及率", percent(latest.get("brand_mention_rate")));
        result.put("引用得分", metric(latest.get("geo_citation_score")));
        result.put("风险分", metric(latest.get("risk_score")));
        result.put("回测完成时间", String.valueOf(latest.get("finished_at")));
        if (rows.size() > 1) {
            double current = number(latest.get("overall_score"));
            double previous = number(rows.get(1).get("overall_score"));
            result.put("较上次综合分", String.format("%+.1f", current - previous));
        } else {
            result.put("较上次综合分", "首次回测，暂无对比基线");
        }
        if (keyword != null && !keyword.isBlank()) result.put("目标关键词", keyword);
        return result;
    }

    private double number(Object value) { return value instanceof Number n ? n.doubleValue() : 0D; }
    private String metric(Object value) { return value == null ? "暂无数据" : String.format("%.1f", number(value)); }
    private String percent(Object value) { return value == null ? "暂无数据" : String.format("%.1f%%", number(value)); }

    private BigDecimal requiredDecimal(Map<String, Object> config, String key) {
        Object value = config.get(key);
        if (value == null) throw new IllegalArgumentException("监测动作缺少真实指标: " + key);
        try { return new BigDecimal(value.toString()); }
        catch (NumberFormatException error) { throw new IllegalArgumentException("监测指标格式不正确: " + key); }
    }

    private Integer requiredInteger(Map<String, Object> config, String key) {
        Object value = config.get(key);
        if (value == null) throw new IllegalArgumentException("监测动作缺少真实指标: " + key);
        try { return Integer.valueOf(value.toString()); }
        catch (NumberFormatException error) { throw new IllegalArgumentException("监测指标格式不正确: " + key); }
    }

    private Map<String, Object> parseConfig(String config) {
        if (config == null || config.isBlank()) {
            return new HashMap<>();
        }
        try {
            return objectMapper.readValue(config, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            logger.warn("解析配置JSON失败，使用空配置: {}", config, e);
            return new HashMap<>();
        }
    }

    private List<String> parseTagsList(Object tagsObj) {
        if (tagsObj == null) {
            return new ArrayList<>();
        }
        if (tagsObj instanceof List) {
            return ((List<?>) tagsObj).stream()
                    .map(Object::toString)
                    .toList();
        }
        String tagsStr = tagsObj.toString();
        if (tagsStr.contains(",")) {
            return List.of(tagsStr.split(","));
        }
        return List.of(tagsStr);
    }
}
