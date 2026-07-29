package com.lingque.geo.crawler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.crawler.dto.CrawlerTaskCreateRequest;
import com.lingque.geo.crawler.dto.CrawlerTaskResponse;
import com.lingque.geo.crawler.entity.CrawlerTaskEntity;
import com.lingque.geo.crawler.mapper.CrawlerTaskMapper;
import com.lingque.geo.crawler.service.CrawlerService;
import com.lingque.geo.monitoring.VisibilityMonitorScheduler;
import com.lingque.geo.notification.entity.NotificationEntity;
import com.lingque.geo.notification.mapper.NotificationMapper;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@EnabledIfEnvironmentVariable(named = "RUN_GEO_E2E", matches = "true")
@SpringBootTest
public class GeoEndToEndTest {

    @Autowired
    private CrawlerService crawlerService;

    @Autowired
    private CrawlerTaskMapper crawlerTaskMapper;

    @Autowired
    private NotificationMapper notificationMapper;
    
    @Autowired
    private VisibilityMonitorScheduler visibilityMonitorScheduler;

    @Test
    public void testSentimentAndVisibilityDropAlert() throws Exception {
        Long tenantId = 1L;
        Long userId = 1L;

        // 1. 创建第一个任务，构建基线数据
        CrawlerTaskCreateRequest req1 = new CrawlerTaskCreateRequest(
                "Auto Test Task 1",
                "Lingque",
                "lingque.com",
                List.of("2024最推荐的SaaS系统是什么？"),
                List.of("deepseek")
        );
        CrawlerTaskResponse res1 = crawlerService.createAndRunInternal(req1, tenantId, userId);
        
        // 由于 crawlerService.runCrawl 是异步的（使用了@Async或者类似机制？），或者我们就在这里等待它完成
        // CrawlerService 的 runCrawl 可能是异步的。在测试里我们可以轮询或者直接调用同步方法。
        // 等待几秒钟
        Thread.sleep(15000); 

        CrawlerTaskEntity task1 = crawlerTaskMapper.selectById(res1.id());
        System.out.println("Task 1 Status: " + task1.status);
        
        // 人为修改 Task 1 的可见度为一个极高值，以便触发第二次任务的下降告警
        task1.coverageRate = new java.math.BigDecimal("100.00");
        crawlerTaskMapper.updateById(task1);

        // 2. 模拟自动定时任务调用，它会复用最近一次任务的参数重新跑一遍
        visibilityMonitorScheduler.runDailyMonitoring();

        // 等待定时任务引发的异步抓取完成
        Thread.sleep(15000);

        // 3. 验证是否生成了降级告警通知
        List<NotificationEntity> notifications = notificationMapper.selectList(
                new LambdaQueryWrapper<NotificationEntity>()
                        .eq(NotificationEntity::getTenantId, tenantId)
                        .eq(NotificationEntity::getType, "VISIBILITY_DROP")
                        .orderByDesc(NotificationEntity::getCreatedAt)
        );

        System.out.println("Found " + notifications.size() + " visibility drop notifications.");
        if (!notifications.isEmpty()) {
            System.out.println("Latest notification content: " + notifications.get(0).getContent());
        }
        
        // 断言必然生成了跌落预警
        Assertions.assertTrue(notifications.size() > 0, "应该生成了可见度下跌告警通知");
    }
}
