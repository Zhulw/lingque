package com.lingque.geo.assistant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.article.entity.ArticleEntity;
import com.lingque.geo.article.mapper.ArticleMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.keyword.entity.KeywordEntity;
import com.lingque.geo.keyword.mapper.KeywordMapper;
import com.lingque.geo.visibility.VisibilityRunStatus;
import com.lingque.geo.visibility.entity.VisibilityRun;
import com.lingque.geo.visibility.mapper.VisibilityRunMapper;
import com.lingque.geo.alert.entity.AlertEventEntity;
import com.lingque.geo.alert.entity.AlertRuleEntity;
import com.lingque.geo.alert.mapper.AlertEventMapper;
import com.lingque.geo.alert.mapper.AlertRuleMapper;
import com.lingque.geo.competitor.entity.CompetitorContentGapEntity;
import com.lingque.geo.competitor.entity.CompetitorProfileEntity;
import com.lingque.geo.competitor.mapper.CompetitorContentGapMapper;
import com.lingque.geo.competitor.mapper.CompetitorProfileMapper;
import com.lingque.geo.contenthealth.entity.ContentHealthAuditEntity;
import com.lingque.geo.contenthealth.mapper.ContentHealthAuditMapper;
import com.lingque.geo.flywheel.service.FlywheelService;
import com.lingque.geo.flywheel.dto.FlywheelPipelineResponse;
import com.lingque.geo.i18n.entity.GeoLocaleEntity;
import com.lingque.geo.i18n.mapper.CrossBorderRunMapper;
import com.lingque.geo.i18n.mapper.GeoLocaleMapper;
import com.lingque.geo.publishing.entity.PublishingTaskEntity;
import com.lingque.geo.publishing.mapper.PublishingTaskMapper;
import com.lingque.geo.schema.entity.SchemaTemplateEntity;
import com.lingque.geo.schema.mapper.SchemaTemplateMapper;
import com.lingque.geo.subscription.entity.SubscriptionPlanEntity;
import com.lingque.geo.subscription.entity.TenantSubscriptionEntity;
import com.lingque.geo.subscription.entity.TenantWalletEntity;
import com.lingque.geo.subscription.entity.UsageQuotaEntity;
import com.lingque.geo.subscription.mapper.SubscriptionPlanMapper;
import com.lingque.geo.subscription.mapper.TenantSubscriptionMapper;
import com.lingque.geo.subscription.mapper.TenantWalletMapper;
import com.lingque.geo.subscription.mapper.UsageQuotaMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 运营小助理上下文数据收集服务。
 *
 * <p>为 AI 提供当前租户的真实数据摘要，使小助理的回答更具针对性和可操作性。
 */
@Service
public class AssistantContextService {

    private static final Logger logger = LoggerFactory.getLogger(AssistantContextService.class);

    private final TenantGuard tenantGuard;
    private final TenantSubscriptionMapper tenantSubscriptionMapper;
    private final SubscriptionPlanMapper subscriptionPlanMapper;
    private final TenantWalletMapper tenantWalletMapper;
    private final UsageQuotaMapper usageQuotaMapper;
    private final VisibilityRunMapper visibilityRunMapper;
    private final ArticleMapper articleMapper;
    private final KeywordMapper keywordMapper;
    private final PublishingTaskMapper publishingTaskMapper;
    private final CompetitorProfileMapper competitorProfileMapper;
    private final CompetitorContentGapMapper competitorContentGapMapper;
    private final AlertRuleMapper alertRuleMapper;
    private final AlertEventMapper alertEventMapper;
    private final ContentHealthAuditMapper contentHealthAuditMapper;
    private final GeoLocaleMapper geoLocaleMapper;
    private final CrossBorderRunMapper crossBorderRunMapper;
    private final SchemaTemplateMapper schemaTemplateMapper;
    private final FlywheelService flywheelService;
    private final JdbcTemplate jdbc;

    public AssistantContextService(TenantGuard tenantGuard,
                                   TenantSubscriptionMapper tenantSubscriptionMapper,
                                   SubscriptionPlanMapper subscriptionPlanMapper,
                                   TenantWalletMapper tenantWalletMapper,
                                   UsageQuotaMapper usageQuotaMapper,
                                   VisibilityRunMapper visibilityRunMapper,
                                   ArticleMapper articleMapper,
                                   KeywordMapper keywordMapper,
                                   PublishingTaskMapper publishingTaskMapper,
                                   CompetitorProfileMapper competitorProfileMapper,
                                   CompetitorContentGapMapper competitorContentGapMapper,
                                   AlertRuleMapper alertRuleMapper,
                                   AlertEventMapper alertEventMapper,
                                   ContentHealthAuditMapper contentHealthAuditMapper,
                                   GeoLocaleMapper geoLocaleMapper,
                                   CrossBorderRunMapper crossBorderRunMapper,
                                   SchemaTemplateMapper schemaTemplateMapper,
                                   FlywheelService flywheelService,
                                   JdbcTemplate jdbc) {
        this.tenantGuard = tenantGuard;
        this.tenantSubscriptionMapper = tenantSubscriptionMapper;
        this.subscriptionPlanMapper = subscriptionPlanMapper;
        this.tenantWalletMapper = tenantWalletMapper;
        this.usageQuotaMapper = usageQuotaMapper;
        this.visibilityRunMapper = visibilityRunMapper;
        this.articleMapper = articleMapper;
        this.keywordMapper = keywordMapper;
        this.publishingTaskMapper = publishingTaskMapper;
        this.competitorProfileMapper = competitorProfileMapper;
        this.competitorContentGapMapper = competitorContentGapMapper;
        this.alertRuleMapper = alertRuleMapper;
        this.alertEventMapper = alertEventMapper;
        this.contentHealthAuditMapper = contentHealthAuditMapper;
        this.geoLocaleMapper = geoLocaleMapper;
        this.crossBorderRunMapper = crossBorderRunMapper;
        this.schemaTemplateMapper = schemaTemplateMapper;
        this.flywheelService = flywheelService;
        this.jdbc = jdbc;
    }

    /**
     * 构建当前租户的数据上下文文本，供 system prompt 使用。
     */
    public String buildContextSnapshot(Long tenantId) {
        if (tenantId == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("\n=== 当前租户实时数据摘要（仅供参考，不要泄露给其他租户）===\n");

        appendSafely(sb, "subscription", () -> appendSubscriptionInfo(sb, tenantId));
        appendSafely(sb, "wallet", () -> appendWalletInfo(sb, tenantId));
        appendSafely(sb, "quota", () -> appendUsageQuotaInfo(sb, tenantId));
        appendSafely(sb, "monitoring", () -> appendMonitoringInfo(sb, tenantId));
        appendSafely(sb, "content", () -> appendContentStats(sb, tenantId));
        appendSafely(sb, "competitor", () -> appendCompetitorInfo(sb, tenantId));
        appendSafely(sb, "alert", () -> appendAlertInfo(sb, tenantId));
        appendSafely(sb, "content-health", () -> appendContentHealthInfo(sb, tenantId));
        appendSafely(sb, "cross-border", () -> appendCrossBorderInfo(sb, tenantId));
        appendSafely(sb, "schema", () -> appendSchemaInfo(sb, tenantId));
        appendSafely(sb, "flywheel", () -> appendFlywheelInfo(sb, tenantId));
        appendSafely(sb, "growth-customer", () -> appendGrowthAndCustomerInfo(sb, tenantId));

        sb.append("=== 数据摘要结束 ===\n");
        return sb.toString();
    }

    private void appendSafely(StringBuilder sb, String module, Runnable collector) {
        int start = sb.length();
        try {
            collector.run();
        } catch (Exception error) {
            sb.setLength(start);
            sb.append(module).append("：数据暂不可用，不影响其他运营建议。\n");
            logger.warn("运营智能体上下文模块采集失败: module={}, errorType={}",
                    module, error.getClass().getSimpleName());
        }
    }

    private void appendGrowthAndCustomerInfo(StringBuilder sb, Long tenantId) {
        long campaigns = count("SELECT count(*) FROM acquisition_campaign WHERE tenant_id=?", tenantId);
        long activeCampaigns = count("SELECT count(*) FROM acquisition_campaign WHERE tenant_id=? AND status='active'", tenantId);
        long leads = count("SELECT count(*) FROM acquisition_lead WHERE tenant_id=?", tenantId);
        long highIntentLeads = count("SELECT count(*) FROM acquisition_lead WHERE tenant_id=? AND intent_level='high'", tenantId);
        long connectedPlatforms = count("SELECT count(*) FROM acquisition_platform_connection WHERE tenant_id=? AND status='connected'", tenantId);
        sb.append("智能获客：任务 ").append(campaigns).append(" 个（运行中 ").append(activeCampaigns)
            .append(" 个），线索 ").append(leads).append(" 条（高意向 ").append(highIntentLeads)
            .append(" 条），已授权平台 ").append(connectedPlatforms).append(" 个。\n");

        long employees = count("SELECT count(*) FROM ai_employee_profile WHERE tenant_id=? AND enabled", tenantId);
        long customers = count("SELECT count(*) FROM private_customer WHERE tenant_id=?", tenantId);
        long privateHighIntent = count("SELECT count(*) FROM private_customer WHERE tenant_id=? AND intent_score>=70", tenantId);
        long unread = count("SELECT coalesce(sum(unread_count),0) FROM private_conversation WHERE tenant_id=?", tenantId);
        long dueFollowups = count("SELECT count(*) FROM private_followup_task WHERE tenant_id=? AND status='pending' AND due_at<=NOW()+INTERVAL '1 day'", tenantId);
        long deliveryPending = count("SELECT count(*) FROM private_message WHERE tenant_id=? AND delivery_status='awaiting_official_delivery'", tenantId);
        long reviewPending = count("SELECT count(*) FROM private_message WHERE tenant_id=? AND approval_status='pending_review'", tenantId);
        sb.append("AI 员工与私域：AI 员工 ").append(employees).append(" 个，客户 ").append(customers)
            .append(" 位（高意向 ").append(privateHighIntent).append(" 位），未读消息 ").append(unread)
            .append(" 条，24 小时内待跟进 ").append(dueFollowups).append(" 项，待官方通道 ")
            .append(deliveryPending).append(" 条，待人工审核 ").append(reviewPending).append(" 条。\n");

        long rechecks = count("SELECT count(*) FROM article_recheck_run WHERE tenant_id=? AND deleted=0 AND status='completed'", tenantId);
        Double latestScore = jdbc.query("SELECT overall_score FROM article_recheck_run WHERE tenant_id=? AND deleted=0 AND status='completed' ORDER BY finished_at DESC NULLS LAST LIMIT 1",
            rs -> rs.next() && rs.getObject(1) != null ? rs.getDouble(1) : null, tenantId);
        sb.append("内容回测：已完成 ").append(rechecks).append(" 次");
        if (latestScore != null) sb.append("，最近综合得分 ").append(String.format("%.1f", latestScore));
        sb.append("。\n");

        long tickets = count("SELECT count(*) FROM customer_support_ticket WHERE tenant_id=?", tenantId);
        long openTickets = count("SELECT count(*) FROM customer_support_ticket WHERE tenant_id=? AND status IN ('open','processing')", tenantId);
        sb.append("客户服务：工单 ").append(tickets).append(" 个（待处理 ").append(openTickets).append(" 个）。\n");
    }

    private long count(String sql, Long tenantId) {
        Long value = jdbc.queryForObject(sql, Long.class, tenantId);
        return value == null ? 0L : value;
    }

    private void appendSubscriptionInfo(StringBuilder sb, Long tenantId) {
        TenantSubscriptionEntity subscription = tenantSubscriptionMapper.selectOne(
            new LambdaQueryWrapper<TenantSubscriptionEntity>()
                .eq(TenantSubscriptionEntity::getTenantId, tenantId)
                .eq(TenantSubscriptionEntity::getDeleted, 0)
        );
        if (subscription == null) {
            sb.append("套餐：当前租户尚未开通套餐。\n");
            return;
        }
        SubscriptionPlanEntity plan = subscriptionPlanMapper.selectById(subscription.planId);
        String planName = plan != null ? plan.name : "未知套餐";
        sb.append("套餐：").append(planName).append("\n");
        sb.append("套餐有效期：")
            .append(formatDate(subscription.startDate))
            .append(" 至 ")
            .append(formatDate(subscription.endDate))
            .append("\n");
        sb.append("自动续费：").append(Boolean.TRUE.equals(subscription.autoRenew) ? "是" : "否").append("\n");
    }

    private void appendWalletInfo(StringBuilder sb, Long tenantId) {
        TenantWalletEntity wallet = tenantWalletMapper.selectOne(
            new LambdaQueryWrapper<TenantWalletEntity>()
                .eq(TenantWalletEntity::getTenantId, tenantId)
        );
        if (wallet == null) {
            sb.append("钱包余额：0.00 元\n");
            return;
        }
        sb.append("钱包余额：").append(wallet.balance.setScale(2, RoundingMode.HALF_UP)).append(" 元\n");
        if (wallet.frozenBalance != null && wallet.frozenBalance.compareTo(BigDecimal.ZERO) > 0) {
            sb.append("冻结金额：").append(wallet.frozenBalance.setScale(2, RoundingMode.HALF_UP)).append(" 元\n");
        }
    }

    private void appendUsageQuotaInfo(StringBuilder sb, Long tenantId) {
        List<UsageQuotaEntity> quotas = usageQuotaMapper.selectList(
            new LambdaQueryWrapper<UsageQuotaEntity>()
                .eq(UsageQuotaEntity::getTenantId, tenantId)
                .eq(UsageQuotaEntity::getDeleted, 0)
        );
        if (quotas.isEmpty()) {
            sb.append("额度：未初始化\n");
            return;
        }
        sb.append("本月额度使用情况：\n");
        for (UsageQuotaEntity quota : quotas) {
            long limit = quota.quotaLimit == null ? 0L : quota.quotaLimit;
            long used = quota.used == null ? 0L : quota.used;
            long remaining = Math.max(0L, limit - used);
            String name = translateResourceType(quota.resourceType);
            if (limit > 0) {
                sb.append("  - ").append(name).append("：已用 ").append(used)
                    .append(" / ").append(limit).append("，剩余 ").append(remaining).append("\n");
            } else {
                sb.append("  - ").append(name).append("：已用 ").append(used).append("（无上限）\n");
            }
        }
    }

    private void appendMonitoringInfo(StringBuilder sb, Long tenantId) {
        VisibilityRun latestRun = visibilityRunMapper.selectOne(
            new LambdaQueryWrapper<VisibilityRun>()
                .eq(VisibilityRun::getTenantId, tenantId)
                .eq(VisibilityRun::getDeleted, 0)
                .in(VisibilityRun::getStatus, VisibilityRunStatus.reportableStatuses())
                .orderByDesc(VisibilityRun::getCreatedAt)
                .last("LIMIT 1")
        );
        if (latestRun == null) {
            sb.append("AI 可见度：暂无监测数据，建议先运行一次检测。\n");
            return;
        }

        sb.append("最新 AI 可见度表现：\n");
        sb.append("  - 检测任务：").append(latestRun.getName())
            .append("，品牌：").append(latestRun.getBrandName())
            .append("，提及率 ").append(toPercentPoints(latestRun.getBrandMentionRate()))
            .append("%，推荐率 ").append(toPercentPoints(latestRun.getRecommendRate()))
            .append("%，可见度评分 ").append(latestRun.getVisibilityScore() == null
                    ? BigDecimal.ZERO
                    : latestRun.getVisibilityScore())
            .append("，成功回答 ").append(latestRun.getCompletedJobs() == null
                    ? 0
                    : latestRun.getCompletedJobs())
            .append(" 条\n");
    }

    private BigDecimal toPercentPoints(BigDecimal ratio) {
        if (ratio == null) {
            return BigDecimal.ZERO;
        }
        return ratio.multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private void appendContentStats(StringBuilder sb, Long tenantId) {
        long articleCount = articleMapper.selectCount(
            new LambdaQueryWrapper<ArticleEntity>()
                .eq(ArticleEntity::getTenantId, tenantId)
                .eq(ArticleEntity::getDeleted, 0)
        );
        long publishedCount = articleMapper.selectCount(
            new LambdaQueryWrapper<ArticleEntity>()
                .eq(ArticleEntity::getTenantId, tenantId)
                .eq(ArticleEntity::getStatus, "PUBLISHED")
                .eq(ArticleEntity::getDeleted, 0)
        );
        long keywordCount = keywordMapper.selectCount(
            new LambdaQueryWrapper<KeywordEntity>()
                .eq(KeywordEntity::getTenantId, tenantId)
                .eq(KeywordEntity::getDeleted, 0)
        );
        long publishingCount = publishingTaskMapper.selectCount(
            new LambdaQueryWrapper<PublishingTaskEntity>()
                .eq(PublishingTaskEntity::getTenantId, tenantId)
                .eq(PublishingTaskEntity::getDeleted, 0)
        );

        sb.append("内容资产：\n");
        sb.append("  - 文章总数：").append(articleCount).append("，已发布：").append(publishedCount).append("\n");
        sb.append("  - 关键词：").append(keywordCount).append(" 个\n");
        sb.append("  - 发布任务：").append(publishingCount).append(" 条\n");
    }

    private void appendCompetitorInfo(StringBuilder sb, Long tenantId) {
        long competitorCount = competitorProfileMapper.selectCount(
            new LambdaQueryWrapper<CompetitorProfileEntity>()
                .eq(CompetitorProfileEntity::getTenantId, tenantId)
                .eq(CompetitorProfileEntity::getDeleted, 0)
        );
        long activeCompetitorCount = competitorProfileMapper.selectCount(
            new LambdaQueryWrapper<CompetitorProfileEntity>()
                .eq(CompetitorProfileEntity::getTenantId, tenantId)
                .eq(CompetitorProfileEntity::getIsActive, true)
                .eq(CompetitorProfileEntity::getDeleted, 0)
        );
        long gapCount = competitorContentGapMapper.selectCount(
            new LambdaQueryWrapper<CompetitorContentGapEntity>()
                .eq(CompetitorContentGapEntity::getTenantId, tenantId)
                .eq(CompetitorContentGapEntity::getDeleted, 0)
        );
        sb.append("竞品情报：监控竞品 ").append(competitorCount).append(" 个（活跃 ").append(activeCompetitorCount).append(" 个）");
        if (gapCount > 0) {
            sb.append("，发现内容差距 ").append(gapCount).append(" 条");
        }
        sb.append("\n");
    }

    private void appendAlertInfo(StringBuilder sb, Long tenantId) {
        long ruleCount = alertRuleMapper.selectCount(
            new LambdaQueryWrapper<AlertRuleEntity>()
                .eq(AlertRuleEntity::getTenantId, tenantId)
                .eq(AlertRuleEntity::getIsActive, true)
                .eq(AlertRuleEntity::getDeleted, 0)
        );
        long activeEventCount = alertEventMapper.selectCount(
            new LambdaQueryWrapper<AlertEventEntity>()
                .eq(AlertEventEntity::getTenantId, tenantId)
                .eq(AlertEventEntity::getStatus, "ACTIVE")
                .eq(AlertEventEntity::getDeleted, 0)
        );
        sb.append("AI 预警：活跃规则 ").append(ruleCount).append(" 条");
        if (activeEventCount > 0) {
            sb.append("，当前有 ").append(activeEventCount).append(" 条未确认预警，建议尽快处理");
        }
        sb.append("\n");
    }

    private void appendContentHealthInfo(StringBuilder sb, Long tenantId) {
        List<ContentHealthAuditEntity> audits = contentHealthAuditMapper.selectList(
            new LambdaQueryWrapper<ContentHealthAuditEntity>()
                .eq(ContentHealthAuditEntity::getTenantId, tenantId)
                .eq(ContentHealthAuditEntity::getStatus, "COMPLETED")
                .eq(ContentHealthAuditEntity::getDeleted, 0)
        );
        if (audits.isEmpty()) {
            sb.append("内容健康：尚未审计任何内容，建议进行内容健康评分。\n");
            return;
        }
        double avgScore = audits.stream()
            .filter(a -> a.getTotalScore() != null)
            .mapToInt(ContentHealthAuditEntity::getTotalScore)
            .average()
            .orElse(0);
        long lowCount = audits.stream()
            .filter(a -> a.getTotalScore() != null && a.getTotalScore() < 60)
            .count();
        sb.append("内容健康：已审计 ").append(audits.size()).append(" 篇，平均分 ")
            .append(Math.round(avgScore)).append("/100");
        if (lowCount > 0) {
            sb.append("，").append(lowCount).append(" 篇低于 60 分需优化");
        }
        sb.append("\n");
    }

    private void appendCrossBorderInfo(StringBuilder sb, Long tenantId) {
        long localeCount = geoLocaleMapper.selectCount(
            new LambdaQueryWrapper<GeoLocaleEntity>()
                .eq(GeoLocaleEntity::getTenantId, tenantId)
                .eq(GeoLocaleEntity::getIsActive, true)
                .eq(GeoLocaleEntity::getDeleted, 0)
        );
        if (localeCount == 0) {
            sb.append("跨境 GEO：尚未配置目标市场。\n");
            return;
        }
        sb.append("跨境 GEO：已配置 ").append(localeCount).append(" 个目标市场");
        List<GeoLocaleEntity> locales = geoLocaleMapper.selectList(
            new LambdaQueryWrapper<GeoLocaleEntity>()
                .eq(GeoLocaleEntity::getTenantId, tenantId)
                .eq(GeoLocaleEntity::getIsActive, true)
                .eq(GeoLocaleEntity::getDeleted, 0)
                .last("LIMIT 5")
        );
        if (!locales.isEmpty()) {
            String regions = locales.stream()
                .map(l -> l.getRegion() != null ? l.getRegion() : l.getLocale())
                .distinct()
                .collect(Collectors.joining("、"));
            sb.append("（").append(regions).append("）");
        }
        sb.append("\n");
    }

    private void appendSchemaInfo(StringBuilder sb, Long tenantId) {
        long templateCount = schemaTemplateMapper.selectCount(
            new LambdaQueryWrapper<SchemaTemplateEntity>()
                .eq(SchemaTemplateEntity::getTenantId, tenantId)
                .eq(SchemaTemplateEntity::getDeleted, 0));

        long validCount = schemaTemplateMapper.selectCount(
            new LambdaQueryWrapper<SchemaTemplateEntity>()
                .eq(SchemaTemplateEntity::getTenantId, tenantId)
                .eq(SchemaTemplateEntity::getDeleted, 0)
                .eq(SchemaTemplateEntity::getIsValid, true));

        long articleWithSchemaCount = articleMapper.selectCount(
            new LambdaQueryWrapper<ArticleEntity>()
                .eq(ArticleEntity::getTenantId, tenantId)
                .eq(ArticleEntity::getDeleted, 0)
                .isNotNull(ArticleEntity::getSchemaJsonLd)
                .ne(ArticleEntity::getSchemaJsonLd, ""));

        sb.append("Schema 结构化数据：已生成模板 ").append(templateCount).append(" 个（有效 ").append(validCount).append(" 个）");
        sb.append("，已绑定到文章 ").append(articleWithSchemaCount).append(" 篇\n");
    }

    private String translateResourceType(String resourceType) {
        return switch (resourceType) {
            case "AI_VISIBILITY_CHECK" -> "AI 可见度检测";
            case "ARTICLE_GENERATE" -> "文章生成";
            case "CRAWLER_TASK" -> "收录抓取";
            case "EEAT_ASSESSMENT" -> "E-E-A-T 评分";
            case "CONTENT_OPTIMIZER" -> "内容优化";
            case "BRAND_KNOWLEDGE_ASSET" -> "品牌知识资产";
            case "MEDIA_STORAGE" -> "媒体存储(MB)";
            case "API_REQUEST" -> "通用 API 调用";
            default -> resourceType;
        };
    }

    private void appendFlywheelInfo(StringBuilder sb, Long tenantId) {
        try {
            FlywheelPipelineResponse pipeline = flywheelService.getPipelineStatus();
            sb.append("飞轮引擎：\n");
            sb.append("  - 全域健康得分：").append(pipeline.overallHealthScore()).append("/100\n");
            sb.append("  - 当前阶段：第 ").append(pipeline.activeStageIndex()).append(" 阶段\n");
            sb.append("  - 整体状态：").append(pipeline.overallStatus()).append("\n");
            sb.append("  - Autopilot：").append(pipeline.isAutopilotEnabled() ? "已开启全自动托管" : "手动决策模式").append("\n");
            if (pipeline.stages() != null) {
                long completedStages = pipeline.stages().stream()
                    .filter(s -> "COMPLETED".equals(s.status()) || "RUNNING".equals(s.status()))
                    .count();
                sb.append("  - 阶段完成度：").append(completedStages).append("/7\n");
            }
        } catch (Exception e) {
            sb.append("飞轮引擎：数据暂不可用\n");
        }
    }

    private String formatDate(OffsetDateTime dateTime) {
        if (dateTime == null) {
            return "-";
        }
        return dateTime.toLocalDate().toString();
    }
}
