package com.lingque.geo.competitor.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.competitor.entity.CompetitorProfileEntity;
import com.lingque.geo.competitor.mapper.CompetitorProfileMapper;
import com.lingque.geo.competitor.service.CompetitorIntelligenceService;
import com.lingque.geo.auth.UserContext;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class CompetitorBenchmarkScheduler {

    private static final Logger log = LoggerFactory.getLogger(CompetitorBenchmarkScheduler.class);

    private final CompetitorIntelligenceService competitorIntelligenceService;
    private final CompetitorProfileMapper profileMapper;

    public CompetitorBenchmarkScheduler(
            CompetitorIntelligenceService competitorIntelligenceService,
            CompetitorProfileMapper profileMapper) {
        this.competitorIntelligenceService = competitorIntelligenceService;
        this.profileMapper = profileMapper;
    }

    /**
     * 每天凌晨 2:00 自动执行竞品可见度检测快照
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void takeDailyBenchmarkSnapshots() {
        log.info("开始执行每日竞品对标快照...");

        List<CompetitorProfileEntity> activeProfiles = profileMapper.selectList(
            new LambdaQueryWrapper<CompetitorProfileEntity>()
                .eq(CompetitorProfileEntity::getIsActive, true)
                .eq(CompetitorProfileEntity::getDeleted, 0));

        for (CompetitorProfileEntity profile : activeProfiles) {
            try {
                UserContext.setTenantId(profile.getTenantId());
                UserContext.setUserId(profile.getUserId());
                competitorIntelligenceService.takeBenchmarkSnapshot(
                    profile.getTenantId(), profile.getId());
            } catch (Exception e) {
                log.error("竞品 {} (id={}) 快照失败: {}",
                    profile.getName(), profile.getId(), e.getMessage());
            } finally {
                UserContext.clear();
            }
        }

        log.info("每日竞品对标快照完成，共处理 {} 个竞品", activeProfiles.size());
    }
}
