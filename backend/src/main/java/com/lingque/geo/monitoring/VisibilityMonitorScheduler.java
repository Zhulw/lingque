package com.lingque.geo.monitoring;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.crawler.entity.CrawlerTaskEntity;
import com.lingque.geo.crawler.mapper.CrawlerTaskMapper;
import com.lingque.geo.crawler.service.CrawlerService;
import com.lingque.geo.crawler.dto.CrawlerTaskCreateRequest;
import com.lingque.geo.notification.NotificationService;
import java.util.List;
import java.util.stream.Collectors;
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
     * 每天凌晨2点定时运行
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void runDailyMonitoring() {
        log.info("开始执行每日可见度监控任务...");
        
        // 1. 获取所有独特的 (tenantId, brandName) 组合（基于最近成功的任务）
        List<CrawlerTaskEntity> latestTasks = crawlerTaskMapper.selectList(
                new LambdaQueryWrapper<CrawlerTaskEntity>()
                        .eq(CrawlerTaskEntity::getStatus, "COMPLETED")
                        .orderByDesc(CrawlerTaskEntity::getCreatedAt)
        );

        // 简单的去重，保留每个 tenant+brand 的最新一条记录
        List<CrawlerTaskEntity> distinctTasks = latestTasks.stream()
                .collect(Collectors.toMap(
                        t -> t.tenantId + "_" + t.brandName,
                        t -> t,
                        (existing, replacement) -> existing // 保留第一条（即最新的）
                ))
                .values().stream().toList();

        for (CrawlerTaskEntity lastTask : distinctTasks) {
            try {
                // 构建新任务请求
                CrawlerTaskCreateRequest request = new CrawlerTaskCreateRequest(
                        lastTask.name + " (自动监控)",
                        lastTask.brandName,
                        lastTask.brandDomain,
                        objectMapper.readValue(lastTask.questionsJson, new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {}),
                        objectMapper.readValue(lastTask.providersJson, new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {})
                );

                crawlerService.createAndRunInternal(request, lastTask.tenantId, lastTask.userId);
            } catch (Exception e) {
                log.error("监控任务调度失败, tenantId={}", lastTask.tenantId, e);
            }
        }
        log.info("每日可见度监控任务调度完成。");
    }
}
