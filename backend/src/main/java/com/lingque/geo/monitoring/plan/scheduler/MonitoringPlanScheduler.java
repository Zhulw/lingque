package com.lingque.geo.monitoring.plan.scheduler;

import com.lingque.geo.monitoring.plan.service.MonitoringPlanService;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 监测计划调度器：每小时检查一次是否有到期且启用的监测计划（分布式锁防重） */
@Component
public class MonitoringPlanScheduler {

    private static final Logger log = LoggerFactory.getLogger(MonitoringPlanScheduler.class);

    private final MonitoringPlanService monitoringPlanService;

    public MonitoringPlanScheduler(MonitoringPlanService monitoringPlanService) {
        this.monitoringPlanService = monitoringPlanService;
    }

    @Scheduled(cron = "0 0 * * * ?")
    @SchedulerLock(name = "MonitoringPlanScheduler.runDuePlans", lockAtMostFor = "30m")
    public void runDuePlans() {
        try {
            monitoringPlanService.runDuePlans();
        } catch (Exception e) {
            log.error("监测计划调度执行失败", e);
        }
    }
}
