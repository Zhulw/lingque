package com.lingque.geo.monitoring;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.crawler.entity.CrawlerTaskEntity;
import com.lingque.geo.crawler.mapper.CrawlerTaskMapper;
import com.lingque.geo.crawler.service.CrawlerService;
import com.lingque.geo.crawler.dto.CrawlerTaskCreateRequest;
import com.lingque.geo.notification.NotificationService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class VisibilityMonitorScheduler {

    private static final Logger log = LoggerFactory.getLogger(VisibilityMonitorScheduler.class);

    private final CrawlerTaskMapper crawlerTaskMapper;
    private final CrawlerService crawlerService;
    private final NotificationService notificationService;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    public VisibilityMonitorScheduler(CrawlerTaskMapper crawlerTaskMapper, CrawlerService crawlerService, NotificationService notificationService, com.fasterxml.jackson.databind.ObjectMapper objectMapper) {
        this.crawlerTaskMapper = crawlerTaskMapper;
        this.crawlerService = crawlerService;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    /**
     * 每天凌晨2点定时运行（分布式锁：防止多实例重复执行）
     */
    @Scheduled(cron = "0 0 2 * * ?")
    @SchedulerLock(name = "VisibilityMonitorScheduler.runDailyMonitoring", lockAtMostFor = "30m")
    public void runDailyMonitoring() {
        log.info("开始执行每日可见度监控任务...");
        
        // 1. 获取所有独特的 (tenantId, brandName) 组合（基于最近成功的任务）
        List<CrawlerTaskEntity> latestTasks = crawlerTaskMapper.selectList(
                new LambdaQueryWrapper<CrawlerTaskEntity>()
                        .eq(CrawlerTaskEntity::getStatus, "COMPLETED")
                        .orderByDesc(CrawlerTaskEntity::getCreatedAt)
        );

        // 去重，保留每个 tenant+brand 的最新一条记录
        List<CrawlerTaskEntity> distinctTasks = latestTasks.stream()
                .collect(Collectors.toMap(
                        t -> t.tenantId + "_" + t.brandName,
                        t -> t,
                        (existing, replacement) -> existing // 保留最新一条
                ))
                .values().stream().toList();

        for (CrawlerTaskEntity lastTask : distinctTasks) {
            try {
                // 校验：若当前品牌已有处于 RUNNING 或 PENDING 状态的任务，跳过自动创建，避免无限堆叠
                Long activeCount = crawlerTaskMapper.selectCount(
                        new LambdaQueryWrapper<CrawlerTaskEntity>()
                                .eq(CrawlerTaskEntity::getTenantId, lastTask.tenantId)
                                .eq(CrawlerTaskEntity::getBrandName, lastTask.brandName)
                                .in(CrawlerTaskEntity::getStatus, "RUNNING", "PENDING")
                );
                if (activeCount != null && activeCount > 0) {
                    log.info("跳过自动监控：品牌 [{}] 已有正在执行的任务 (tenantId={})", lastTask.brandName, lastTask.tenantId);
                    continue;
                }

                // 校验：若最近 20 小时内已经创建过包含 (自动监控) 的任务，跳过
                Long recentAutoCount = crawlerTaskMapper.selectCount(
                        new LambdaQueryWrapper<CrawlerTaskEntity>()
                                .eq(CrawlerTaskEntity::getTenantId, lastTask.tenantId)
                                .eq(CrawlerTaskEntity::getBrandName, lastTask.brandName)
                                .ge(CrawlerTaskEntity::getCreatedAt, LocalDateTime.now().minusHours(20))
                                .like(CrawlerTaskEntity::getName, "(自动监控)")
                );
                if (recentAutoCount != null && recentAutoCount > 0) {
                    log.info("跳过自动监控：品牌 [{}] 20小时内已调度过自动监控任务", lastTask.brandName);
                    continue;
                }

                // 规范任务名称，避免连续堆叠 "(自动监控) (自动监控)"
                String baseName = lastTask.name != null ? lastTask.name.replace("(自动监控)", "").trim() : "抓取任务";
                String taskName = baseName + " (自动监控)";

                // 构建新任务请求
                CrawlerTaskCreateRequest request = new CrawlerTaskCreateRequest(
                        taskName,
                        lastTask.brandName,
                        lastTask.brandDomain,
                        objectMapper.readValue(lastTask.questionsJson, new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {}),
                        objectMapper.readValue(lastTask.providersJson, new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {})
                );

                crawlerService.createAndRunInternal(request, lastTask.tenantId, lastTask.userId);
            } catch (Exception e) {
                log.error("监控任务调度失败, tenantId={}, brand={}", lastTask.tenantId, lastTask.brandName, e);
            }
        }
        log.info("每日可见度监控任务调度完成。");
    }
}
