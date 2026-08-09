package com.lingque.geo.report.scheduler;

import com.lingque.geo.report.service.ReportDigestService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 每周摘要邮件调度器。
 *
 * <p>每周一 09:00 为所有已订阅每周摘要的租户发送上周数据汇总邮件。
 */
@Component
public class ReportDigestScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReportDigestScheduler.class);

    private final JdbcTemplate jdbcTemplate;
    private final ReportDigestService digestService;

    public ReportDigestScheduler(JdbcTemplate jdbcTemplate, ReportDigestService digestService) {
        this.jdbcTemplate = jdbcTemplate;
        this.digestService = digestService;
    }

    @Scheduled(cron = "0 0 9 * * MON")
    public void sendWeeklyDigests() {
        log.info("开始发送每周摘要邮件...");
        List<Long> tenantIds = jdbcTemplate.queryForList("""
                SELECT DISTINCT tenant_id FROM notification_setting
                WHERE deleted = 0 AND weekly_digest_enabled = TRUE
                  AND recipient_email IS NOT NULL AND btrim(recipient_email) <> ''
                """, Long.class);
        for (Long tenantId : tenantIds) {
            try {
                digestService.sendDigestForTenant(tenantId);
            } catch (Exception e) {
                log.warn("每周摘要发送失败 tenant={}, error={}", tenantId, e.getMessage());
            }
        }
        log.info("每周摘要邮件发送完成，共处理租户 {} 个", tenantIds.size());
    }
}
