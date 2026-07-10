package com.lingque.geo.subscription.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.subscription.entity.SubscriptionPlanEntity;
import com.lingque.geo.subscription.entity.TenantSubscriptionEntity;
import com.lingque.geo.subscription.mapper.SubscriptionPlanMapper;
import com.lingque.geo.subscription.mapper.TenantSubscriptionMapper;
import com.lingque.geo.subscription.service.RechargeService;
import com.lingque.geo.subscription.service.SubscriptionService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 订阅生命周期调度器。
 *
 * <p>每天 00:10 检查租户订阅状态：
 * <ul>
 *   <li>已过期的订阅标记为 EXPIRED</li>
 *   <li>开启自动续费且余额充足的租户自动续期一个月</li>
 *   <li>余额不足时仅标记过期，不强制扣款</li>
 * </ul></p>
 */
@Component
public class SubscriptionLifecycleScheduler {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionLifecycleScheduler.class);

    private final TenantSubscriptionMapper tenantSubscriptionMapper;
    private final SubscriptionPlanMapper subscriptionPlanMapper;
    private final SubscriptionService subscriptionService;
    private final RechargeService rechargeService;

    public SubscriptionLifecycleScheduler(TenantSubscriptionMapper tenantSubscriptionMapper,
                                          SubscriptionPlanMapper subscriptionPlanMapper,
                                          SubscriptionService subscriptionService,
                                          RechargeService rechargeService) {
        this.tenantSubscriptionMapper = tenantSubscriptionMapper;
        this.subscriptionPlanMapper = subscriptionPlanMapper;
        this.subscriptionService = subscriptionService;
        this.rechargeService = rechargeService;
    }

    @Scheduled(cron = "0 10 0 * * ?")
    @Transactional
    public void processSubscriptionLifecycle() {
        OffsetDateTime now = OffsetDateTime.now();
        log.info("开始处理订阅生命周期，当前时间：{}", now);

        List<TenantSubscriptionEntity> activeSubscriptions = tenantSubscriptionMapper.selectList(
            new LambdaQueryWrapper<TenantSubscriptionEntity>()
                .eq(TenantSubscriptionEntity::getDeleted, 0)
                .eq(TenantSubscriptionEntity::getStatus, "ACTIVE")
        );

        for (TenantSubscriptionEntity subscription : activeSubscriptions) {
            try {
                if (subscription.endDate == null || !now.isAfter(subscription.endDate)) {
                    continue;
                }

                if (Boolean.TRUE.equals(subscription.autoRenew)) {
                    boolean renewed = tryRenew(subscription);
                    if (renewed) {
                        log.info("租户 {} 订阅已自动续期", subscription.tenantId);
                        continue;
                    }
                }

                subscription.status = "EXPIRED";
                tenantSubscriptionMapper.updateById(subscription);
                log.info("租户 {} 订阅已过期", subscription.tenantId);
            } catch (Exception e) {
                log.error("处理租户 {} 订阅生命周期失败", subscription.tenantId, e);
            }
        }
    }

    private boolean tryRenew(TenantSubscriptionEntity subscription) {
        SubscriptionPlanEntity plan = subscriptionPlanMapper.selectById(subscription.planId);
        if (plan == null || plan.deleted != 0) {
            return false;
        }

        BigDecimal price = plan.price;
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            // 免费套餐直接续期
            extendSubscription(subscription);
            return true;
        }

        String orderNo = generateOrderNo();
        try {
            rechargeService.deductBalance(subscription.tenantId, price, orderNo,
                "自动续期套餐: " + plan.name);
            extendSubscription(subscription);
            // 续期后重置额度
            subscriptionService.resetUsageQuotas(subscription.tenantId);
            return true;
        } catch (BizException e) {
            log.warn("租户 {} 自动续期失败：{}", subscription.tenantId, e.getMessage());
            return false;
        }
    }

    private void extendSubscription(TenantSubscriptionEntity subscription) {
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime currentEnd = subscription.endDate != null && now.isBefore(subscription.endDate)
            ? subscription.endDate : now;
        subscription.endDate = currentEnd.plusMonths(1);
        subscription.startDate = now;
        subscription.status = "ACTIVE";
        subscription.totalAmount = subscription.totalAmount != null ? subscription.totalAmount : BigDecimal.ZERO;
        subscription.paidAmount = subscription.totalAmount;
        tenantSubscriptionMapper.updateById(subscription);
    }

    private String generateOrderNo() {
        return "RN" + System.currentTimeMillis() + String.format("%04d", (int) (Math.random() * 10000));
    }
}
