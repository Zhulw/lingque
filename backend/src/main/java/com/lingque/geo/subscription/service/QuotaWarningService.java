package com.lingque.geo.subscription.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.notification.NotificationService;
import com.lingque.geo.subscription.entity.QuotaWarningRecordEntity;
import com.lingque.geo.subscription.entity.UsageQuotaEntity;
import com.lingque.geo.subscription.mapper.QuotaWarningRecordMapper;
import com.lingque.geo.subscription.mapper.UsageQuotaMapper;
import com.lingque.geo.user.entity.SysUserEntity;
import com.lingque.geo.user.mapper.SysUserMapper;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 额度使用预警服务。
 *
 * <p>按使用率 70%/85%/95% 三级预警：首次达到阈值时向租户全部激活成员发送站内通知，
 * 引导前往"套餐与额度"页充值或升级。已触发的等级记录到 quota_warning_record，
 * 月度额度重置后自动清空以便下个周期重新预警。
 */
@Service
public class QuotaWarningService {

    private static final Logger log = LoggerFactory.getLogger(QuotaWarningService.class);

    /** 预警阈值（使用率百分比），依次递增 */
    public static final int[] WARNING_LEVELS = {70, 85, 95};

    private final UsageQuotaMapper usageQuotaMapper;
    private final QuotaWarningRecordMapper warningRecordMapper;
    private final SysUserMapper userMapper;
    private final NotificationService notificationService;

    public QuotaWarningService(UsageQuotaMapper usageQuotaMapper,
                               QuotaWarningRecordMapper warningRecordMapper,
                               SysUserMapper userMapper,
                               NotificationService notificationService) {
        this.usageQuotaMapper = usageQuotaMapper;
        this.warningRecordMapper = warningRecordMapper;
        this.userMapper = userMapper;
        this.notificationService = notificationService;
    }

    /**
     * 扫描全部租户的额度使用情况，触发未通知过的预警等级。
     * 由调度器周期性调用，也可在额度扣减后手动调用。
     *
     * <p>不使用外层事务：逐条记录独立提交，避免单个租户失败回滚全部；
     * 站内通知为外部副作用，与 DB 记录解耦，逐用户容错。
     */
    public void scanAndNotify() {
        List<UsageQuotaEntity> quotas = usageQuotaMapper.selectList(
            new LambdaQueryWrapper<UsageQuotaEntity>()
                .eq(UsageQuotaEntity::getDeleted, 0)
                .gt(UsageQuotaEntity::getQuotaLimit, 0)
        );
        for (UsageQuotaEntity quota : quotas) {
            try {
                checkQuota(quota);
            } catch (Exception e) {
                log.warn("额度预警检查失败: tenantId={}, resourceType={}, error={}",
                    quota.getTenantId(), quota.getResourceType(), e.getMessage());
            }
        }
    }

    private void checkQuota(UsageQuotaEntity quota) {
        long limit = quota.getQuotaLimit();
        long used = quota.getUsed() == null ? 0L : quota.getUsed();
        double percentage = limit > 0 ? (double) used / limit * 100 : 0;

        for (int level : WARNING_LEVELS) {
            if (percentage < level) {
                continue;
            }
            if (warningRecordMapper.selectCount(new LambdaQueryWrapper<QuotaWarningRecordEntity>()
                    .eq(QuotaWarningRecordEntity::getTenantId, quota.getTenantId())
                    .eq(QuotaWarningRecordEntity::getResourceType, quota.getResourceType())
                    .eq(QuotaWarningRecordEntity::getWarningLevel, level)
                    .eq(QuotaWarningRecordEntity::getDeleted, 0)) > 0) {
                continue;
            }
            sendWarning(quota, level, used, limit, percentage);
        }
    }

    private void sendWarning(UsageQuotaEntity quota, int level, long used, long limit, double percentage) {
        QuotaWarningRecordEntity record = new QuotaWarningRecordEntity();
        record.tenantId = quota.getTenantId();
        record.resourceType = quota.getResourceType();
        record.warningLevel = level;
        record.sentAt = java.time.OffsetDateTime.now();
        record.deleted = 0;
        try {
            warningRecordMapper.insert(record);
        } catch (org.springframework.dao.DuplicateKeyException ignored) {
            // 并发扫描时另一线程已插入该等级记录，幂等跳过
            return;
        }

        String resourceName = translateResourceType(quota.getResourceType());
        String title = level >= 95 ? "额度即将耗尽，请及时补充" : "额度使用已达 " + level + "%";
        String content = String.format(
            "「%s」本月已使用 %d/%d（%.0f%%）。%s建议前往【套餐与额度】页面充值或升级套餐，避免影响业务。",
            resourceName, used, limit, percentage,
            level >= 95 ? "额度即将耗尽！" : "");

        List<SysUserEntity> recipients = userMapper.selectList(
            new LambdaQueryWrapper<SysUserEntity>()
                .eq(SysUserEntity::getTenantId, quota.getTenantId())
                .eq(SysUserEntity::getDeleted, 0)
                .eq(SysUserEntity::getStatus, "ACTIVE")
        );
        for (SysUserEntity user : recipients) {
            try {
                notificationService.pushNotification(
                    quota.getTenantId(),
                    user.getId(),
                    "QUOTA_WARNING",
                    title,
                    content,
                    level >= 95 ? "HIGH" : (level >= 85 ? "MEDIUM" : "LOW"),
                    "USAGE_QUOTA",
                    quota.getId(),
                    "/workspace/wallet"
                );
            } catch (Exception e) {
                log.warn("额度预警通知发送失败: tenantId={}, userId={}, error={}",
                    quota.getTenantId(), user.getId(), e.getMessage());
            }
        }
        log.info("额度预警已发送: tenantId={}, resourceType={}, level={}%", quota.getTenantId(), quota.getResourceType(), level);
    }

    /**
     * 额度重置后清理该租户的预警记录，使下个计费周期可重新触发。
     */
    public void clearWarnings(Long tenantId) {
        if (tenantId == null) {
            return;
        }
        warningRecordMapper.clearWarnings(tenantId);
    }

    private String translateResourceType(String resourceType) {
        return switch (resourceType) {
            case "AI_VISIBILITY_CHECK" -> "AI可见度检测";
            case "ARTICLE_GENERATE" -> "文章生成";
            case "CRAWLER_TASK" -> "爬虫抓取";
            case "EEAT_ASSESSMENT" -> "E-E-A-T评分";
            case "CONTENT_OPTIMIZER" -> "内容优化";
            case "BRAND_KNOWLEDGE_ASSET" -> "品牌知识资产";
            case "MEDIA_STORAGE" -> "媒体存储空间";
            case "API_REQUEST" -> "API调用";
            default -> resourceType;
        };
    }
}
