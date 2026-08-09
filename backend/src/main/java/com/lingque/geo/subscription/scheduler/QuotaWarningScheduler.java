package com.lingque.geo.subscription.scheduler;

import com.lingque.geo.subscription.service.QuotaWarningService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 额度使用预警调度器。
 *
 * <p>每天 09:00 / 15:00 / 21:00 检查各租户额度使用率，触发 70%/85%/95% 三级预警通知。
 */
@Component
public class QuotaWarningScheduler {

    private static final Logger log = LoggerFactory.getLogger(QuotaWarningScheduler.class);

    private final QuotaWarningService quotaWarningService;

    public QuotaWarningScheduler(QuotaWarningService quotaWarningService) {
        this.quotaWarningService = quotaWarningService;
    }

    @Scheduled(cron = "0 10 9,15,21 * * ?")
    public void scanQuotaWarnings() {
        log.info("开始扫描额度使用预警...");
        quotaWarningService.scanAndNotify();
    }
}
