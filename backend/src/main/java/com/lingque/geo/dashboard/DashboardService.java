package com.lingque.geo.dashboard;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.article.mapper.ArticleMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.keyword.mapper.KeywordMapper;
import com.lingque.geo.media.mapper.MediaOutletMapper;
import com.lingque.geo.monitoring.entity.MonitoringRecordEntity;
import com.lingque.geo.monitoring.mapper.MonitoringRecordMapper;
import com.lingque.geo.publishing.mapper.PublishingTaskMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {

    private final ArticleMapper articleMapper;
    private final MediaOutletMapper mediaOutletMapper;
    private final KeywordMapper keywordMapper;
    private final PublishingTaskMapper publishingTaskMapper;
    private final MonitoringRecordMapper monitoringRecordMapper;
    private final TenantGuard tenantGuard;

    public DashboardService(
            ArticleMapper articleMapper,
            MediaOutletMapper mediaOutletMapper,
            KeywordMapper keywordMapper,
            PublishingTaskMapper publishingTaskMapper,
            MonitoringRecordMapper monitoringRecordMapper,
            TenantGuard tenantGuard
    ) {
        this.articleMapper = articleMapper;
        this.mediaOutletMapper = mediaOutletMapper;
        this.keywordMapper = keywordMapper;
        this.publishingTaskMapper = publishingTaskMapper;
        this.monitoringRecordMapper = monitoringRecordMapper;
        this.tenantGuard = tenantGuard;
    }

    public Map<String, Object> getDashboardStats() {
        Long tenantId = tenantGuard.requireTenantId();

        Map<String, Object> stats = new HashMap<>();

        LambdaQueryWrapper<com.lingque.geo.article.entity.ArticleEntity> articleWrapper = new LambdaQueryWrapper<>();
        articleWrapper.eq(com.lingque.geo.article.entity.ArticleEntity::getTenantId, tenantId);
        articleWrapper.eq(com.lingque.geo.article.entity.ArticleEntity::getDeleted, 0);
        long articleCount = articleMapper.selectCount(articleWrapper);

        LambdaQueryWrapper<com.lingque.geo.media.entity.MediaOutletEntity> mediaWrapper = new LambdaQueryWrapper<>();
        mediaWrapper.eq(com.lingque.geo.media.entity.MediaOutletEntity::getTenantId, tenantId);
        mediaWrapper.eq(com.lingque.geo.media.entity.MediaOutletEntity::getDeleted, 0);
        mediaWrapper.eq(com.lingque.geo.media.entity.MediaOutletEntity::getIsAvailable, true);
        long mediaCount = mediaOutletMapper.selectCount(mediaWrapper);

        LambdaQueryWrapper<com.lingque.geo.keyword.entity.KeywordEntity> keywordWrapper = new LambdaQueryWrapper<>();
        keywordWrapper.eq(com.lingque.geo.keyword.entity.KeywordEntity::getTenantId, tenantId);
        keywordWrapper.eq(com.lingque.geo.keyword.entity.KeywordEntity::getDeleted, 0);
        long keywordCount = keywordMapper.selectCount(keywordWrapper);

        LambdaQueryWrapper<com.lingque.geo.publishing.entity.PublishingTaskEntity> taskWrapper = new LambdaQueryWrapper<>();
        taskWrapper.eq(com.lingque.geo.publishing.entity.PublishingTaskEntity::getTenantId, tenantId);
        taskWrapper.eq(com.lingque.geo.publishing.entity.PublishingTaskEntity::getDeleted, 0);
        long taskCount = publishingTaskMapper.selectCount(taskWrapper);

        LambdaQueryWrapper<com.lingque.geo.publishing.entity.PublishingTaskEntity> completedTaskWrapper = new LambdaQueryWrapper<>();
        completedTaskWrapper.eq(com.lingque.geo.publishing.entity.PublishingTaskEntity::getTenantId, tenantId);
        completedTaskWrapper.eq(com.lingque.geo.publishing.entity.PublishingTaskEntity::getDeleted, 0);
        completedTaskWrapper.eq(com.lingque.geo.publishing.entity.PublishingTaskEntity::getStatus, "COMPLETED");
        long completedTaskCount = publishingTaskMapper.selectCount(completedTaskWrapper);

        stats.put("articleCount", articleCount);
        stats.put("mediaCount", mediaCount);
        stats.put("keywordCount", keywordCount);
        stats.put("taskCount", taskCount);
        stats.put("completedTaskCount", completedTaskCount);

        LambdaQueryWrapper<MonitoringRecordEntity> latestRecordWrapper = new LambdaQueryWrapper<>();
        latestRecordWrapper.eq(MonitoringRecordEntity::getTenantId, tenantId);
        latestRecordWrapper.orderByDesc(MonitoringRecordEntity::getRecordedAt).last("LIMIT 1");
        MonitoringRecordEntity latestRecord = monitoringRecordMapper.selectOne(latestRecordWrapper);

        BigDecimal mentionRate = BigDecimal.ZERO;
        BigDecimal recommendRate = BigDecimal.ZERO;

        if (latestRecord != null) {
            mentionRate = latestRecord.mentionRate != null ? latestRecord.mentionRate : BigDecimal.ZERO;
            recommendRate = latestRecord.recommendRate != null ? latestRecord.recommendRate : BigDecimal.ZERO;
        }

        stats.put("mentionRate", mentionRate);
        stats.put("recommendRate", recommendRate);

        OffsetDateTime thirtyDaysAgo = OffsetDateTime.now().minusDays(30);
        LambdaQueryWrapper<MonitoringRecordEntity> oldRecordWrapper = new LambdaQueryWrapper<>();
        oldRecordWrapper.eq(MonitoringRecordEntity::getTenantId, tenantId);
        oldRecordWrapper.lt(MonitoringRecordEntity::getRecordedAt, thirtyDaysAgo);
        oldRecordWrapper.orderByDesc(MonitoringRecordEntity::getRecordedAt).last("LIMIT 1");
        MonitoringRecordEntity oldRecord = monitoringRecordMapper.selectOne(oldRecordWrapper);

        BigDecimal growthRate = BigDecimal.ZERO;
        if (oldRecord != null && oldRecord.mentionRate != null && oldRecord.mentionRate.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal oldValue = oldRecord.mentionRate;
            BigDecimal newValue = mentionRate;
            growthRate = newValue.subtract(oldValue)
                    .divide(oldValue, 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);
        }

        stats.put("growthRate", growthRate);

        return stats;
    }
}
