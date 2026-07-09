package com.lingque.geo.assistant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.article.entity.ArticleEntity;
import com.lingque.geo.article.mapper.ArticleMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.keyword.entity.KeywordEntity;
import com.lingque.geo.keyword.mapper.KeywordMapper;
import com.lingque.geo.monitoring.entity.MonitoringRecordEntity;
import com.lingque.geo.monitoring.mapper.MonitoringRecordMapper;
import com.lingque.geo.publishing.entity.PublishingTaskEntity;
import com.lingque.geo.publishing.mapper.PublishingTaskMapper;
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

/**
 * 运营小助理上下文数据收集服务。
 *
 * <p>为 AI 提供当前租户的真实数据摘要，使小助理的回答更具针对性和可操作性。
 */
@Service
public class AssistantContextService {

    private final TenantGuard tenantGuard;
    private final TenantSubscriptionMapper tenantSubscriptionMapper;
    private final SubscriptionPlanMapper subscriptionPlanMapper;
    private final TenantWalletMapper tenantWalletMapper;
    private final UsageQuotaMapper usageQuotaMapper;
    private final MonitoringRecordMapper monitoringRecordMapper;
    private final ArticleMapper articleMapper;
    private final KeywordMapper keywordMapper;
    private final PublishingTaskMapper publishingTaskMapper;

    public AssistantContextService(TenantGuard tenantGuard,
                                   TenantSubscriptionMapper tenantSubscriptionMapper,
                                   SubscriptionPlanMapper subscriptionPlanMapper,
                                   TenantWalletMapper tenantWalletMapper,
                                   UsageQuotaMapper usageQuotaMapper,
                                   MonitoringRecordMapper monitoringRecordMapper,
                                   ArticleMapper articleMapper,
                                   KeywordMapper keywordMapper,
                                   PublishingTaskMapper publishingTaskMapper) {
        this.tenantGuard = tenantGuard;
        this.tenantSubscriptionMapper = tenantSubscriptionMapper;
        this.subscriptionPlanMapper = subscriptionPlanMapper;
        this.tenantWalletMapper = tenantWalletMapper;
        this.usageQuotaMapper = usageQuotaMapper;
        this.monitoringRecordMapper = monitoringRecordMapper;
        this.articleMapper = articleMapper;
        this.keywordMapper = keywordMapper;
        this.publishingTaskMapper = publishingTaskMapper;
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

        appendSubscriptionInfo(sb, tenantId);
        appendWalletInfo(sb, tenantId);
        appendUsageQuotaInfo(sb, tenantId);
        appendMonitoringInfo(sb, tenantId);
        appendContentStats(sb, tenantId);

        sb.append("=== 数据摘要结束 ===\n");
        return sb.toString();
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
        List<MonitoringRecordEntity> records = monitoringRecordMapper.selectList(
            new LambdaQueryWrapper<MonitoringRecordEntity>()
                .eq(MonitoringRecordEntity::getTenantId, tenantId)
                .orderByDesc(MonitoringRecordEntity::getRecordedAt)
                .last("LIMIT 10")
        );
        if (records.isEmpty()) {
            sb.append("AI 可见度：暂无监测数据，建议先运行一次检测。\n");
            return;
        }

        Map<String, MonitoringRecordEntity> latestByPlatform = records.stream()
            .collect(Collectors.toMap(
                r -> r.platform,
                r -> r,
                (existing, replacement) -> replacement
            ));

        sb.append("最新 AI 可见度表现：\n");
        for (MonitoringRecordEntity record : latestByPlatform.values()) {
            sb.append("  - ").append(record.platform)
                .append("：提及率 ").append(record.mentionRate)
                .append("%，推荐率 ").append(record.recommendRate)
                .append("%，总提及 ").append(record.totalMentions).append(" 次\n");
        }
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

    private String formatDate(OffsetDateTime dateTime) {
        if (dateTime == null) {
            return "-";
        }
        return dateTime.toLocalDate().toString();
    }
}
