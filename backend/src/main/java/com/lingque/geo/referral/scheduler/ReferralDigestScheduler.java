package com.lingque.geo.referral.scheduler;

import com.lingque.geo.referral.service.ReferralDigestService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * AI 流量归因摘要调度：每天 09:00 扫描启用订阅的租户成员，
 * 日报/周报按各自频率到期后发送摘要邮件（频率判断在服务内完成）。
 */
@Component
public class ReferralDigestScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReferralDigestScheduler.class);

    private final ReferralDigestService digestService;

    public ReferralDigestScheduler(ReferralDigestService digestService) {
        this.digestService = digestService;
    }

    @Scheduled(cron = "0 0 9 * * ?")
    public void sendDueDigests() {
        try {
            digestService.sendDueDigests();
        } catch (Exception e) {
            log.error("AI 归因摘要调度执行失败", e);
        }
    }
}
