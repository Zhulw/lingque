package com.lingque.geo.subscription.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.subscription.entity.TenantSubscriptionEntity;
import com.lingque.geo.subscription.entity.UsageQuotaEntity;
import com.lingque.geo.subscription.mapper.TenantSubscriptionMapper;
import com.lingque.geo.subscription.mapper.UsageQuotaMapper;
import com.lingque.geo.subscription.service.SubscriptionService;
import java.time.OffsetDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 租户月度额度自动重置调度器。
 *
 * <p>每天 00:05 检查是否有额度记录的 nextResetAt 已到期或为空，若到期则按当前套餐重置已用量。
 * 使用原子更新避免与正在进行的额度扣减产生并发冲突。</p>
 */
@Component
public class UsageQuotaResetScheduler {

    private static final Logger log = LoggerFactory.getLogger(UsageQuotaResetScheduler.class);

    private final UsageQuotaMapper usageQuotaMapper;
    private final TenantSubscriptionMapper tenantSubscriptionMapper;
    private final SubscriptionService subscriptionService;
    private final com.lingque.geo.subscription.service.QuotaWarningService quotaWarningService;

    public UsageQuotaResetScheduler(UsageQuotaMapper usageQuotaMapper,
                                    TenantSubscriptionMapper tenantSubscriptionMapper,
                                    SubscriptionService subscriptionService,
                                    com.lingque.geo.subscription.service.QuotaWarningService quotaWarningService) {
        this.usageQuotaMapper = usageQuotaMapper;
        this.tenantSubscriptionMapper = tenantSubscriptionMapper;
        this.subscriptionService = subscriptionService;
        this.quotaWarningService = quotaWarningService;
    }

    @Scheduled(cron = "0 5 0 * * ?")
    public void resetExpiredQuotas() {
        OffsetDateTime now = OffsetDateTime.now();
        List<UsageQuotaEntity> expiredQuotas = usageQuotaMapper.selectList(
            new LambdaQueryWrapper<UsageQuotaEntity>()
                .eq(UsageQuotaEntity::getDeleted, 0)
                .and(w -> w.le(UsageQuotaEntity::getNextResetAt, now).or().isNull(UsageQuotaEntity::getNextResetAt))
        );

        if (expiredQuotas.isEmpty()) {
            return;
        }

        log.info("发现 {} 条需要重置的额度记录", expiredQuotas.size());
        for (UsageQuotaEntity quota : expiredQuotas) {
            try {
                Long tenantId = quota.getTenantId();
                TenantSubscriptionEntity subscription = tenantSubscriptionMapper.selectOne(
                    new LambdaQueryWrapper<TenantSubscriptionEntity>()
                        .eq(TenantSubscriptionEntity::getTenantId, tenantId)
                        .eq(TenantSubscriptionEntity::getDeleted, 0)
                );
                if (subscription == null) {
                    log.warn("租户 {} 没有有效订阅，跳过额度重置", tenantId);
                    continue;
                }

                // 先原子性重置单条额度记录，再调用服务刷新额度上限
                OffsetDateTime nextReset = calculateNextResetAt(now);
                int affected = usageQuotaMapper.atomicReset(quota.id, now, nextReset);
                if (affected > 0) {
                    subscriptionService.resetUsageQuotas(tenantId);
                    // 清理上个月度周期的预警记录，使新周期可重新预警
                    quotaWarningService.clearWarnings(tenantId);
                    log.info("租户 {} 额度已重置", tenantId);
                }
            } catch (Exception e) {
                log.error("重置租户 {} 额度失败", quota.getTenantId(), e);
            }
        }
    }

    private OffsetDateTime calculateNextResetAt(OffsetDateTime from) {
        return from.plusMonths(1).with(TemporalAdjusters.firstDayOfMonth()).withHour(0).withMinute(0).withSecond(0).withNano(0);
    }
}
