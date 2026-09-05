package com.lingque.geo.content.generation.service;

import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import com.lingque.geo.subscription.service.SubscriptionService;

@Service
public class ContentGenerationRecoveryService {
    private static final Logger log = LoggerFactory.getLogger(ContentGenerationRecoveryService.class);
    private static final String RESTART_MESSAGE = "服务重启导致生成任务中断，请重新生成";
    private static final String TIMEOUT_MESSAGE = "生成任务超过最大等待时间且无运行心跳，请重新生成";

    private final JdbcTemplate jdbcTemplate;
    private final SubscriptionService subscriptionService;
    private final LocalDateTime processStartedAt = LocalDateTime.now();

    @Value("${lingque.ai.generation.stale-timeout-seconds:900}")
    private long staleTimeoutSeconds;

    public ContentGenerationRecoveryService(JdbcTemplate jdbcTemplate, SubscriptionService subscriptionService) {
        this.jdbcTemplate = jdbcTemplate;
        this.subscriptionService = subscriptionService;
    }

    /** 当前实现的生成线程驻留在 JVM 内存中，因此服务启动前仍为 running 的任务必然已经中断。 */
    @EventListener(ApplicationReadyEvent.class)
    public void recoverAfterRestart() {
        int recovered = failBefore(processStartedAt, RESTART_MESSAGE);
        if (recovered > 0) {
            log.warn("已终止 {} 个因服务重启遗留的文章生成任务", recovered);
        }
    }

    /** 心跳超过阈值仍未更新时自动结束任务，防止前端无限轮询。 */
    @Scheduled(fixedDelayString = "${lingque.ai.generation.recovery-interval-ms:60000}")
    public void recoverTimedOutTasks() {
        LocalDateTime cutoff = LocalDateTime.now().minusSeconds(Math.max(60, staleTimeoutSeconds));
        int recovered = failBefore(cutoff, TIMEOUT_MESSAGE);
        if (recovered > 0) {
            log.warn("已终止 {} 个无心跳超时的文章生成任务", recovered);
        }
    }

    private int failBefore(LocalDateTime cutoff, String message) {
        // 先记录被回收的任务，逐条返还已扣额度（幂等），避免 UPDATE 语句无法拿到记录明细
        List<Long> affectedIds = jdbcTemplate.queryForList(
                "SELECT id FROM ai_generation_record WHERE status = 'running' AND deleted = 0 AND updated_at < ?",
                Long.class, cutoff);
        int updated = jdbcTemplate.update("""
                UPDATE ai_generation_record
                SET status = 'failed', progress = 0, progress_stage = 'failed',
                    quota_refunded = 1, error_message = ?, updated_at = NOW()
                WHERE status = 'running' AND deleted = 0 AND updated_at < ?
                """, message, cutoff);
        for (Long id : affectedIds) {
            refundIfNotRefunded(id);
        }
        return updated;
    }

    /** 超时/中断任务视为已扣额度，自动返还（单条容错，不因单条失败中断整批） */
    private void refundIfNotRefunded(Long recordId) {
        try {
            List<Long> tenantIds = jdbcTemplate.queryForList(
                    "SELECT tenant_id FROM ai_generation_record WHERE id = ? AND deleted = 0", Long.class, recordId);
            if (tenantIds.isEmpty()) {
                return;
            }
            subscriptionService.refundQuota(tenantIds.getFirst(), "ARTICLE_GENERATE", 1);
            log.info("已自动返还超时生成任务额度 recordId={}, tenantId={}", recordId, tenantIds.getFirst());
        } catch (Exception e) {
            log.warn("超时生成任务额度返还失败 recordId={}: {}", recordId, e.getMessage());
        }
    }
}
