package com.lingque.geo.subscription.scheduler;

import com.lingque.geo.subscription.service.RechargeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RechargeScheduler {

    private static final Logger logger = LoggerFactory.getLogger(RechargeScheduler.class);

    private final RechargeService rechargeService;

    public RechargeScheduler(RechargeService rechargeService) {
        this.rechargeService = rechargeService;
    }

    /**
     * 每 5 分钟关闭一次过期待支付订单。
     */
    @Scheduled(cron = "0 0/5 * * * ?")
    public void closeExpiredOrders() {
        try {
            rechargeService.closeExpiredOrders();
        } catch (Exception e) {
            logger.error("关闭过期充值订单失败", e);
        }
    }
}
