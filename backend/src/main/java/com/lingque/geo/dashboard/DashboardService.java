package com.lingque.geo.dashboard;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.article.mapper.ArticleMapper;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.keyword.mapper.KeywordMapper;
import com.lingque.geo.media.mapper.MediaOutletMapper;
import com.lingque.geo.monitoring.entity.MonitoringRecordEntity;
import com.lingque.geo.monitoring.mapper.MonitoringRecordMapper;
import com.lingque.geo.publishing.mapper.PublishingTaskMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {

    private final ArticleMapper articleMapper;
    private final MediaOutletMapper mediaOutletMapper;
    private final KeywordMapper keywordMapper;
    private final PublishingTaskMapper publishingTaskMapper;
    private final MonitoringRecordMapper monitoringRecordMapper;

    public DashboardService(
            ArticleMapper articleMapper,
            MediaOutletMapper mediaOutletMapper,
            KeywordMapper keywordMapper,
            PublishingTaskMapper publishingTaskMapper,
            MonitoringRecordMapper monitoringRecordMapper
    ) {
        this.articleMapper = articleMapper;
        this.mediaOutletMapper = mediaOutletMapper;
        this.keywordMapper = keywordMapper;
        this.publishingTaskMapper = publishingTaskMapper;
        this.monitoringRecordMapper = monitoringRecordMapper;
    }

    public Map<String, Object> getDashboardStats() {
        Long tenantId = UserContext.getTenantId();

        Map<String, Object> stats = new HashMap<>();

        // 基础统计
        LambdaQueryWrapper<com.lingque.geo.article.entity.ArticleEntity> articleWrapper = new LambdaQueryWrapper<>();
        articleWrapper.eq(com.lingque.geo.article.entity.ArticleEntity::getDeleted, 0);
        if (tenantId != null) {
            articleWrapper.eq(com.lingque.geo.article.entity.ArticleEntity::getTenantId, tenantId);
        }
        long articleCount = articleMapper.selectCount(articleWrapper);

        LambdaQueryWrapper<com.lingque.geo.media.entity.MediaOutletEntity> mediaWrapper = new LambdaQueryWrapper<>();
        mediaWrapper.eq(com.lingque.geo.media.entity.MediaOutletEntity::getDeleted, 0)
                .eq(com.lingque.geo.media.entity.MediaOutletEntity::getIsAvailable, true);
        if (tenantId != null) {
            mediaWrapper.eq(com.lingque.geo.media.entity.MediaOutletEntity::getTenantId, tenantId);
        }
        long mediaCount = mediaOutletMapper.selectCount(mediaWrapper);

        LambdaQueryWrapper<com.lingque.geo.keyword.entity.KeywordEntity> keywordWrapper = new LambdaQueryWrapper<>();
        keywordWrapper.eq(com.lingque.geo.keyword.entity.KeywordEntity::getDeleted, 0);
        if (tenantId != null) {
            keywordWrapper.eq(com.lingque.geo.keyword.entity.KeywordEntity::getTenantId, tenantId);
        }
        long keywordCount = keywordMapper.selectCount(keywordWrapper);

        LambdaQueryWrapper<com.lingque.geo.publishing.entity.PublishingTaskEntity> taskWrapper = new LambdaQueryWrapper<>();
        taskWrapper.eq(com.lingque.geo.publishing.entity.PublishingTaskEntity::getDeleted, 0);
        if (tenantId != null) {
            taskWrapper.eq(com.lingque.geo.publishing.entity.PublishingTaskEntity::getTenantId, tenantId);
        }
        long taskCount = publishingTaskMapper.selectCount(taskWrapper);

        LambdaQueryWrapper<com.lingque.geo.publishing.entity.PublishingTaskEntity> completedTaskWrapper = new LambdaQueryWrapper<>();
        completedTaskWrapper.eq(com.lingque.geo.publishing.entity.PublishingTaskEntity::getDeleted, 0)
                .eq(com.lingque.geo.publishing.entity.PublishingTaskEntity::getStatus, "COMPLETED");
        if (tenantId != null) {
            completedTaskWrapper.eq(com.lingque.geo.publishing.entity.PublishingTaskEntity::getTenantId, tenantId);
        }
        long completedTaskCount = publishingTaskMapper.selectCount(completedTaskWrapper);

        stats.put("articleCount", articleCount);
        stats.put("mediaCount", mediaCount);
        stats.put("keywordCount", keywordCount);
        stats.put("taskCount", taskCount);
        stats.put("completedTaskCount", completedTaskCount);

        // AI可见度监测数据
        LambdaQueryWrapper<MonitoringRecordEntity> latestRecordWrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) {
            latestRecordWrapper.eq(MonitoringRecordEntity::getTenantId, tenantId);
        }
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

        // 计算增长率（与30天前的数据对比）
        OffsetDateTime thirtyDaysAgo = OffsetDateTime.now().minusDays(30);
        LambdaQueryWrapper<MonitoringRecordEntity> oldRecordWrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) {
            oldRecordWrapper.eq(MonitoringRecordEntity::getTenantId, tenantId);
        }
        oldRecordWrapper.lt(MonitoringRecordEntity::getRecordedAt, thirtyDaysAgo)
                .orderByDesc(MonitoringRecordEntity::getRecordedAt)
                .last("LIMIT 1");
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
