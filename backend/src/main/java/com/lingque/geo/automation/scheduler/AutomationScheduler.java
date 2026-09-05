package com.lingque.geo.automation.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.automation.entity.AutomationEntity;
import com.lingque.geo.automation.entity.AutomationRunEntity;
import com.lingque.geo.automation.executor.AutomationExecutor;
import com.lingque.geo.automation.mapper.AutomationMapper;
import com.lingque.geo.automation.mapper.AutomationRunMapper;
import com.lingque.geo.auth.UserContext;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AutomationScheduler {
    private static final Logger logger = LoggerFactory.getLogger(AutomationScheduler.class);

    private final AutomationMapper automationMapper;
    private final AutomationRunMapper automationRunMapper;
    private final AutomationExecutor automationExecutor;
    private final ObjectMapper objectMapper;

    public AutomationScheduler(
            AutomationMapper automationMapper,
            AutomationRunMapper automationRunMapper,
            AutomationExecutor automationExecutor,
            ObjectMapper objectMapper
    ) {
        this.automationMapper = automationMapper;
        this.automationRunMapper = automationRunMapper;
        this.automationExecutor = automationExecutor;
        this.objectMapper = objectMapper;
    }

    @Scheduled(cron = "0 * * * * ?")
    @SchedulerLock(name = "AutomationScheduler.executeScheduledAutomations", lockAtMostFor = "10m")
    public void executeScheduledAutomations() {
        logger.debug("检查需要执行的定时自动化任务");

        LambdaQueryWrapper<AutomationEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AutomationEntity::getDeleted, 0)
                .eq(AutomationEntity::getIsActive, true)
                .eq(AutomationEntity::getTriggerType, "SCHEDULE");

        List<AutomationEntity> automations = automationMapper.selectList(wrapper);

        for (AutomationEntity automation : automations) {
            if (shouldExecute(automation)) {
                try {
                    UserContext.setTenantId(automation.tenantId);
                    UserContext.setUserId(automation.userId);
                    logger.info("执行定时自动化任务: {}", automation.name);
                    automationExecutor.execute(automation);
                } catch (Exception e) {
                    logger.error("定时自动化任务执行失败: {}", automation.name, e);
                } finally {
                    UserContext.clear();
                }
            }
        }
    }

    private boolean shouldExecute(AutomationEntity automation) {
        if (automation.lastRunAt == null) {
            return true;
        }

        int intervalMinutes = parseIntervalMinutes(automation.triggerConfig);

        OffsetDateTime nextExecuteTime = automation.lastRunAt.plusMinutes(intervalMinutes);

        return OffsetDateTime.now().isAfter(nextExecuteTime);
    }

    private int parseIntervalMinutes(String triggerConfig) {
        if (triggerConfig == null || triggerConfig.isBlank()) {
            return 60;
        }
        try {
            Map<String, Object> config = objectMapper.readValue(
                    triggerConfig, new TypeReference<Map<String, Object>>() {}
            );
            Object interval = config.get("interval");
            if (interval != null) {
                return Integer.parseInt(interval.toString());
            }
        } catch (Exception e) {
            logger.warn("解析执行间隔失败，使用默认值60分钟", e);
        }
        return 60;
    }

    @Scheduled(cron = "0 0 * * * ?")
    public void cleanupOldRuns() {
        logger.info("清理过期的自动化执行记录");

        OffsetDateTime threshold = OffsetDateTime.now().minusDays(30);
        LambdaQueryWrapper<AutomationRunEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.lt(AutomationRunEntity::getCreatedAt, threshold);

        int deletedCount = automationRunMapper.delete(wrapper);
        logger.info("已清理{}条过期执行记录", deletedCount);
    }
}
