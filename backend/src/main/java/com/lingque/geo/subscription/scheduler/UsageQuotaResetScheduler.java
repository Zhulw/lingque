package com.lingque.geo.subscription.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.subscription.entity.TenantSubscriptionEntity;
import com.lingque.geo.subscription.entity.UsageQuotaEntity;
import com.lingque.geo.subscription.mapper.TenantSubscriptionMapper;
import com.lingque.geo.subscription.mapper.UsageQuotaMapper;
import com.lingque.geo.subscription.service.SubscriptionService;
import java.time.OffsetDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 租户月度额度自动重置调度器。
 *
 * <p>每天 00:05 检查是否有额度记录的 nextResetAt 已到期，若到期则按当前套餐重置已用量。
 */
@Component
public class UsageQuotaResetScheduler {

    private static final Logger log = LoggerFactory.getLogger(UsageQuotaResetScheduler.class);

    private final UsageQuotaMapper usageQuotaMapper;
    private final TenantSubscriptionMapper tenantSubscriptionMapper;
    private final SubscriptionService subscriptionService;

    public UsageQuotaResetScheduler(UsageQuotaMapper usageQuotaMapper,
                                    TenantSubscriptionMapper tenantSubscriptionMapper,
                                    SubscriptionService subscriptionService) {
        this.usageQuotaMapper = usageQuotaMapper;
        this.tenantSubscriptionMapper = tenantSubscriptionMapper;
        this.subscriptionService = subscriptionService;
    }

    @Scheduled(cron = "0 5 0 * * ?")
    public void resetExpiredQuotas() {
        OffsetDateTime now = OffsetDateTime.now();
        List<UsageQuotaEntity> expiredQuotas = usageQuotaMapper.selectList(
            new LambdaQueryWrapper<UsageQuotaEntity>()
                .eq(UsageQuotaEntity::getDeleted, 0)
                .le(UsageQuotaEntity::getNextResetAt, now)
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
                subscriptionService.resetUsageQuotas(tenantId);
                log.info("租户 {} 额度已重置", tenantId);
            } catch (Exception e) {
                log.error("重置租户 {} 额度失败", quota.getTenantId(), e);
            }
        }
    }
}
