package com.lingque.geo.content.generation.service;

import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class ContentGenerationRecoveryService {
    private static final Logger log = LoggerFactory.getLogger(ContentGenerationRecoveryService.class);
    private static final String RESTART_MESSAGE = "服务重启导致生成任务中断，请重新生成";
    private static final String TIMEOUT_MESSAGE = "生成任务超过最大等待时间且无运行心跳，请重新生成";

    private final JdbcTemplate jdbcTemplate;
    private final LocalDateTime processStartedAt = LocalDateTime.now();

    @Value("${lingque.ai.generation.stale-timeout-seconds:900}")
    private long staleTimeoutSeconds;

    public ContentGenerationRecoveryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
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
        return jdbcTemplate.update("""
                UPDATE ai_generation_record
                SET status = 'failed', progress = 0, progress_stage = 'failed',
                    error_message = ?, updated_at = NOW()
                WHERE status = 'running' AND deleted = 0 AND updated_at < ?
                """, message, cutoff);
    }
}
