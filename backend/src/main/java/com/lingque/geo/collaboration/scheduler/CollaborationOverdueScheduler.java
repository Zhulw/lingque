package com.lingque.geo.collaboration.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.collaboration.entity.CollaborationTaskEntity;
import com.lingque.geo.collaboration.mapper.CollaborationTaskMapper;
import com.lingque.geo.notification.NotificationService;
import com.lingque.geo.notification.entity.NotificationEntity;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 协作任务逾期提醒调度器。
 *
 * <p>每日 09:30 扫描已逾期但未完成的任务，若尚未给负责人发送过逾期通知，
 * 则推送一条站内通知（单条任务失败不影响其它任务）。
 */
@Component
public class CollaborationOverdueScheduler {

    private static final Logger log = LoggerFactory.getLogger(CollaborationOverdueScheduler.class);
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CollaborationTaskMapper taskMapper;
    private final NotificationService notificationService;

    public CollaborationOverdueScheduler(CollaborationTaskMapper taskMapper,
                                         NotificationService notificationService) {
        this.taskMapper = taskMapper;
        this.notificationService = notificationService;
    }

    @Scheduled(cron = "0 30 9 * * ?")
    public void checkOverdueTasks() {
        List<CollaborationTaskEntity> overdueTasks = taskMapper.selectList(new LambdaQueryWrapper<CollaborationTaskEntity>()
                .eq(CollaborationTaskEntity::getDeleted, 0)
                .in(CollaborationTaskEntity::getStatus, List.of("OPEN", "IN_PROGRESS"))
                .lt(CollaborationTaskEntity::getDueAt, Timestamp.from(Instant.now())));

        int notified = 0;
        for (CollaborationTaskEntity task : overdueTasks) {
            try {
                if (notifyIfNeeded(task)) {
                    notified++;
                }
            } catch (Exception e) {
                // 逐任务容错：单条失败不中断
                log.warn("协作任务逾期提醒失败, taskId={}, error={}", task.getId(), e.getMessage());
            }
        }
        log.info("协作任务逾期扫描完成：共 {} 个逾期任务，新发提醒 {} 个", overdueTasks.size(), notified);
    }

    /** 若该任务尚未给负责人发过逾期通知，则推送一条，返回是否发送 */
    private boolean notifyIfNeeded(CollaborationTaskEntity task) {
        if (task.getAssigneeId() == null || task.getDueAt() == null) {
            return false;
        }
        Long count = notificationService.count(new LambdaQueryWrapper<NotificationEntity>()
                .eq(NotificationEntity::getTenantId, task.getTenantId())
                .eq(NotificationEntity::getUserId, task.getAssigneeId())
                .eq(NotificationEntity::getRelatedType, "COLLABORATION_OVERDUE")
                .eq(NotificationEntity::getRelatedId, task.getId())
                .eq(NotificationEntity::getDeleted, 0));
        if (count != null && count > 0) {
            return false;
        }
        String dueAtText = task.getDueAt().toLocalDateTime().format(DTF);
        notificationService.pushNotification(
                task.getTenantId(), task.getAssigneeId(), "COLLABORATION_OVERDUE",
                "任务已逾期：" + task.getTitle(),
                "任务「" + task.getTitle() + "」已于 " + dueAtText + " 截止，请尽快完成处理。",
                "HIGH", "TASK", task.getId(), "/workspace/collaboration");
        return true;
    }
}
