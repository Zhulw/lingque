package com.lingque.geo.report.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.notification.MailService;
import com.lingque.geo.notification.entity.NotificationSettingEntity;
import com.lingque.geo.notification.mapper.NotificationSettingMapper;
import com.lingque.geo.report.dto.ReportInsightDtos.DigestPreviewResponse;
import com.lingque.geo.visibility.entity.VisibilityRun;
import com.lingque.geo.visibility.mapper.VisibilityRunMapper;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 每周摘要邮件：聚合近 7 天品牌可见度、内容发布、引流转化与额度使用情况，
 * 发送给已订阅每周摘要（weekly_digest_enabled）的租户成员。
 */
@Service
public class ReportDigestService {

    private static final Logger log = LoggerFactory.getLogger(ReportDigestService.class);

    private static final List<String> PUBLISHED_STATUS = List.of("PUBLISHED", "SUCCESS");

    private final JdbcTemplate jdbcTemplate;
    private final MailService mailService;
    private final NotificationSettingMapper settingMapper;
    private final VisibilityRunMapper runMapper;
    private final TenantGuard tenantGuard;

    public ReportDigestService(JdbcTemplate jdbcTemplate,
                               MailService mailService,
                               NotificationSettingMapper settingMapper,
                               VisibilityRunMapper runMapper,
                               TenantGuard tenantGuard) {
        this.jdbcTemplate = jdbcTemplate;
        this.mailService = mailService;
        this.settingMapper = settingMapper;
        this.runMapper = runMapper;
        this.tenantGuard = tenantGuard;
    }

    /** 预览当前租户近 7 天摘要（登录后调用） */
    public DigestPreviewResponse preview() {
        Long tenantId = tenantGuard.requireTenantId();
        return buildDigest(tenantId, weekAgo(), Timestamp.from(java.time.Instant.now()));
    }

    /** 发送指定租户的每周摘要（供调度器调用） */
    @Transactional
    public void sendDigestForTenant(Long tenantId) {
        List<Map<String, Object>> subscribers = jdbcTemplate.queryForList("""
                SELECT user_id, recipient_email, smtp_host, smtp_port, smtp_username, smtp_password
                FROM notification_setting
                WHERE deleted = 0 AND tenant_id = ? AND weekly_digest_enabled = TRUE
                  AND recipient_email IS NOT NULL AND btrim(recipient_email) <> ''
                  AND (last_digest_sent_at IS NULL OR last_digest_sent_at < NOW() - INTERVAL '7 days')
                """, tenantId);
        if (subscribers.isEmpty()) {
            return;
        }
        Timestamp until = Timestamp.from(java.time.Instant.now());
        DigestPreviewResponse digest = buildDigest(tenantId, weekAgo(), until);
        if (digest == null) {
            return;
        }
        String subject = "【" + digest.brandName() + "】GEO 每周摘要 · " + digest.period();
        String html = buildDigestHtml(digest);
        for (Map<String, Object> row : subscribers) {
            try {
                NotificationSettingEntity setting = new NotificationSettingEntity();
                setting.setSmtpHost(str(row.get("smtp_host")));
                setting.setSmtpPort(row.get("smtp_port") == null ? null : ((Number) row.get("smtp_port")).intValue());
                setting.setSmtpUsername(str(row.get("smtp_username")));
                setting.setSmtpPassword(str(row.get("smtp_password")));
                String to = str(row.get("recipient_email"));
                boolean sent = mailService.sendAlertEmail(to, subject, html, setting);
                if (sent) {
                    jdbcTemplate.update(
                            "UPDATE notification_setting SET last_digest_sent_at = NOW(), updated_at = NOW() WHERE tenant_id = ? AND user_id = ?",
                            tenantId, row.get("user_id"));
                    log.info("每周摘要已发送 tenant={}, to={}", tenantId, to);
                }
            } catch (Exception e) {
                log.warn("每周摘要发送失败 tenant={}, error={}", tenantId, e.getMessage());
            }
        }
    }

    /** 构建摘要数据；近 7 天无任何数据时返回 null */
    private DigestPreviewResponse buildDigest(Long tenantId, Timestamp since, Timestamp until) {
        String brandName = queryString("""
                SELECT COALESCE(
                    (SELECT brand_name FROM visibility_run
                      WHERE tenant_id = ? AND deleted = 0
                        AND status IN ('completed','partial_failed')
                      ORDER BY completed_at DESC LIMIT 1),
                    (SELECT name FROM tenant WHERE id = ?))
                """, tenantId, tenantId);

        VisibilityRun latest = queryLatestRun(tenantId, since);
        VisibilityRun previous = queryPreviousRun(tenantId, latest);
        if (latest == null && previous == null) {
            return null;
        }
        String score = latest == null || latest.getVisibilityScore() == null ? "—"
                : latest.getVisibilityScore().stripTrailingZeros().toPlainString() + "%";
        String scoreChange = calcScoreChange(latest, previous);

        long mentionCount = queryCount("""
                SELECT COUNT(*) FROM visibility_response
                WHERE tenant_id = ? AND deleted = 0 AND brand_mentioned = TRUE AND created_at >= ? AND created_at < ?
                """, tenantId, since, until);
        long recommendCount = queryCount("""
                SELECT COUNT(*) FROM visibility_response
                WHERE tenant_id = ? AND deleted = 0 AND recommended = TRUE AND created_at >= ? AND created_at < ?
                """, tenantId, since, until);
        long newRecommendations = queryCount("""
                SELECT COUNT(*) FROM visibility_recommendation
                WHERE tenant_id = ? AND deleted = 0 AND status = 'open' AND created_at >= ? AND created_at < ?
                """, tenantId, since, until);
        long publishedArticles = queryCount("""
                SELECT COUNT(*) FROM article_publish_record
                WHERE tenant_id = ? AND deleted = 0 AND publish_status IN ('published','success')
                  AND created_at >= ? AND created_at < ?
                """, tenantId, since, until);
        long referralConversions = queryCount("""
                SELECT COUNT(*) FROM ai_referral_event
                WHERE tenant_id = ? AND event_type = 'conversion' AND created_at >= ? AND created_at < ?
                """, tenantId, since, until);
        String quotaStatus = queryQuotaStatus(tenantId);

        String highlights = buildHighlights(scoreChange, mentionCount, recommendCount,
                newRecommendations, publishedArticles, referralConversions);
        String period = LocalDateTime.now().minusDays(6).toLocalDate() + " ~ " + LocalDateTime.now().toLocalDate();
        return new DigestPreviewResponse(
                brandName, period, score, scoreChange, mentionCount, recommendCount,
                newRecommendations, publishedArticles, referralConversions, 0, quotaStatus, highlights);
    }

    private VisibilityRun queryLatestRun(Long tenantId, Timestamp since) {
        List<VisibilityRun> runs = runMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<VisibilityRun>()
                        .eq(VisibilityRun::getTenantId, tenantId)
                        .eq(VisibilityRun::getDeleted, 0)
                        .in(VisibilityRun::getStatus, List.of("completed", "partial_failed"))
                        .orderByDesc(VisibilityRun::getCompletedAt)
                        .last("LIMIT 1"));
        return runs.isEmpty() ? null : runs.get(0);
    }

    private VisibilityRun queryPreviousRun(Long tenantId, VisibilityRun latest) {
        if (latest == null || latest.getCompletedAt() == null) {
            return null;
        }
        List<VisibilityRun> runs = runMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<VisibilityRun>()
                        .eq(VisibilityRun::getTenantId, tenantId)
                        .eq(VisibilityRun::getDeleted, 0)
                        .in(VisibilityRun::getStatus, List.of("completed", "partial_failed"))
                        .lt(VisibilityRun::getCompletedAt, latest.getCompletedAt())
                        .orderByDesc(VisibilityRun::getCompletedAt)
                        .last("LIMIT 1"));
        return runs.isEmpty() ? null : runs.get(0);
    }

    private String calcScoreChange(VisibilityRun latest, VisibilityRun previous) {
        if (latest == null || latest.getVisibilityScore() == null) return "+0%";
        if (previous == null || previous.getVisibilityScore() == null) return "首次检测";
        double diff = latest.getVisibilityScore().doubleValue() - previous.getVisibilityScore().doubleValue();
        return String.format("%+.1f%%", diff);
    }

    private String queryQuotaStatus(Long tenantId) {
        try {
            Double max = jdbcTemplate.queryForObject("""
                    SELECT MAX(used * 100.0 / quota_limit) FROM usage_quota
                    WHERE tenant_id = ? AND deleted = 0 AND quota_limit > 0
                    """, Double.class, tenantId);
            if (max == null) return "暂无额度数据";
            if (max >= 95) return "额度即将耗尽，请及时补充";
            if (max >= 70) return "部分额度消耗较快，建议关注";
            return "额度使用正常";
        } catch (Exception e) {
            return "暂无额度数据";
        }
    }

    private String buildHighlights(String scoreChange, long mention, long recommend,
                                   long recommendations, long published, long conversions) {
        StringBuilder sb = new StringBuilder();
        if (scoreChange.startsWith("+")) sb.append("可见度较上次提升 ").append(scoreChange).append("；");
        else if (scoreChange.startsWith("-")) sb.append("可见度较上次下降 ").append(scoreChange).append("，建议回测发布内容；");
        sb.append("本周被提及 ").append(mention).append(" 次、被推荐 ").append(recommend).append(" 次；");
        if (recommendations > 0) sb.append("新增 ").append(recommendations).append(" 条优化建议待处理；");
        if (published > 0) sb.append("发布内容 ").append(published).append(" 篇；");
        if (conversions > 0) sb.append("AI 引流带来转化 ").append(conversions).append(" 次。");
        else sb.append("暂未产生 AI 引流转化，可优化内容中被引用的比例。");
        return sb.toString();
    }

    private String buildDigestHtml(DigestPreviewResponse d) {
        return """
            <!DOCTYPE html>
            <html>
            <head><meta charset="UTF-8"></head>
            <body style="font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; background: #f5f5f5; margin: 0; padding: 20px;">
              <div style="max-width: 640px; margin: 0 auto; background: #fff; border-radius: 12px; overflow: hidden; box-shadow: 0 2px 8px rgba(0,0,0,0.08);">
                <div style="background: linear-gradient(135deg, #0f766e, #14b8a6); padding: 24px; color: #fff;">
                  <h1 style="margin: 0 0 4px; font-size: 20px;">%s · GEO 每周摘要</h1>
                  <p style="margin: 0; font-size: 13px; opacity: 0.85;">统计周期：%s</p>
                </div>
                <div style="padding: 24px;">
                  <table style="width: 100%%; border-collapse: collapse; margin-bottom: 20px;">
                    <tr>
                      <td style="padding: 10px; background: #f0fdfa; border-radius: 8px; text-align: center; width: 25%%;">
                        <div style="font-size: 12px; color: #64748b;">可见度得分</div>
                        <div style="font-size: 20px; font-weight: 700; color: #0f766e;">%s</div>
                        <div style="font-size: 11px; color: #64748b;">%s</div>
                      </td>
                      <td style="width: 10px;"></td>
                      <td style="padding: 10px; background: #f0fdfa; border-radius: 8px; text-align: center; width: 25%%;">
                        <div style="font-size: 12px; color: #64748b;">被提及</div>
                        <div style="font-size: 20px; font-weight: 700; color: #0f766e;">%s 次</div>
                        <div style="font-size: 11px; color: #64748b;">被推荐 %s 次</div>
                      </td>
                      <td style="width: 10px;"></td>
                      <td style="padding: 10px; background: #f0fdfa; border-radius: 8px; text-align: center; width: 25%%;">
                        <div style="font-size: 12px; color: #64748b;">发布内容</div>
                        <div style="font-size: 20px; font-weight: 700; color: #0f766e;">%s 篇</div>
                        <div style="font-size: 11px; color: #64748b;">AI 转化 %s 次</div>
                      </td>
                    </tr>
                  </table>
                  <div style="border-left: 3px solid #14b8a6; padding: 12px 16px; background: #f8fafc; border-radius: 0 8px 8px 0; margin-bottom: 16px;">
                    <p style="margin: 0 0 6px; font-weight: 600; color: #1f2937;">本周要点</p>
                    <p style="margin: 0; color: #4b5563; line-height: 1.7; font-size: 13px;">%s</p>
                  </div>
                  <table style="width: 100%%; border-collapse: collapse; margin-bottom: 16px; font-size: 13px;">
                    <tr><td style="padding: 6px 12px; color: #6b7280;">新增优化建议</td><td style="padding: 6px 12px; font-weight: 600; text-align: right;">%s 条</td></tr>
                    <tr><td style="padding: 6px 12px; color: #6b7280;">额度状态</td><td style="padding: 6px 12px; font-weight: 600; text-align: right;">%s</td></tr>
                  </table>
                  <a href="http://www.lingquegeo.com/workspace/monitoring" style="display: inline-block; padding: 10px 24px; background: #0f766e; color: #fff; text-decoration: none; border-radius: 8px; font-weight: 500;">查看检测报告</a>
                  <p style="margin-top: 24px; font-size: 12px; color: #9ca3af; text-align: center;">此邮件由灵雀 GEO 增长平台自动发送，可在「设置 → 通知设置」中关闭每周摘要</p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(
                d.brandName(), d.period(),
                d.visibilityScore(), d.scoreChange(),
                d.mentionCount(), d.recommendCount(),
                d.publishedArticles(), d.referralConversions(),
                d.highlights(),
                d.newRecommendations(), d.quotaStatus()
        );
    }

    private Timestamp weekAgo() {
        return Timestamp.from(LocalDateTime.now().minusDays(7).atZone(ZoneId.systemDefault()).toInstant());
    }

    private long queryCount(String sql, Object... args) {
        try {
            Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
            return value == null ? 0L : value;
        } catch (Exception e) {
            return 0L;
        }
    }

    private String queryString(String sql, Object... args) {
        try {
            String value = jdbcTemplate.queryForObject(sql, String.class, args);
            return value == null ? "品牌" : value;
        } catch (Exception e) {
            return "品牌";
        }
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
