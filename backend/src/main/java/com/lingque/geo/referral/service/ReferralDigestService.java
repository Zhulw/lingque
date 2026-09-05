package com.lingque.geo.referral.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.notification.MailService;
import com.lingque.geo.notification.entity.NotificationSettingEntity;
import com.lingque.geo.referral.dto.ReferralDtos.AttributionKeywordItem;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralDigestSetting;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralDigestUpdateRequest;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralOverviewResponse;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralPlatformItem;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralTotals;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * AI 流量归因日报/周报订阅：按用户订阅频率把归因摘要（AI 会话/转化/金额 + 平台/关键词亮点）
 * 发送到收件邮箱。SMTP 与收件邮箱复用「通知设置」中的配置。
 */
@Service
public class ReferralDigestService {

    private static final Logger log = LoggerFactory.getLogger(ReferralDigestService.class);

    private final JdbcTemplate jdbcTemplate;
    private final AiReferralService referralService;
    private final MailService mailService;
    private final TenantGuard tenantGuard;

    public ReferralDigestService(JdbcTemplate jdbcTemplate,
                                 AiReferralService referralService,
                                 MailService mailService,
                                 TenantGuard tenantGuard) {
        this.jdbcTemplate = jdbcTemplate;
        this.referralService = referralService;
        this.mailService = mailService;
        this.tenantGuard = tenantGuard;
    }

    // ─── 订阅设置（登录后，租户+用户维度） ────────────────

    public ReferralDigestSetting getSetting() {
        return querySetting(tenantGuard.requireTenantId(), tenantGuard.requireUserId());
    }

    @Transactional
    public ReferralDigestSetting updateSetting(ReferralDigestUpdateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        boolean enabled = request.enabled();
        String frequency = normalizeFrequency(request.frequency());
        String email = request.email() == null || request.email().isBlank() ? null : request.email().trim();

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM notification_setting WHERE tenant_id = ? AND user_id = ? AND deleted = 0",
                Integer.class, tenantId, userId);
        if (count == null || count == 0) {
            jdbcTemplate.update("""
                    INSERT INTO notification_setting
                        (id, tenant_id, user_id, referral_digest_enabled, referral_digest_frequency,
                         recipient_email, deleted, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, 0, NOW(), NOW())
                    """, IdWorker.getId(), tenantId, userId, enabled, frequency, email);
        } else {
            jdbcTemplate.update("""
                    UPDATE notification_setting
                    SET referral_digest_enabled = ?, referral_digest_frequency = ?,
                        recipient_email = COALESCE(?, recipient_email), updated_at = NOW()
                    WHERE tenant_id = ? AND user_id = ? AND deleted = 0
                    """, enabled, frequency, email, tenantId, userId);
        }
        return querySetting(tenantId, userId);
    }

    /** 发送测试摘要邮件给当前用户（不改变订阅状态） */
    public void sendTest() {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        ReferralDigestSetting setting = querySetting(tenantId, userId);
        if (!StringUtils.hasText(setting.email())) {
            throw new BizException("请先在通知设置中配置收件邮箱，或在下方填写收件邮箱");
        }
        NotificationSettingEntity smtp = smtpEntity(tenantId, userId);
        String subject = "【" + brandName(tenantId) + "】AI 流量归因摘要 · 测试";
        String html = buildHtml(tenantId, "DAILY");
        boolean sent = mailService.sendAlertEmail(setting.email(), subject, html, smtp);
        if (!sent) {
            throw new BizException("邮件发送失败，请先在系统设置中配置 SMTP 发件账号");
        }
        log.info("AI 归因摘要测试邮件已发送 tenant={}, to={}", tenantId, setting.email());
    }

    // ─── 调度发送（无登录上下文） ────────────────────────

    /** 扫描所有启用订阅的租户成员，按频率到期发送摘要邮件 */
    public void sendDueDigests() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT tenant_id, user_id, recipient_email, smtp_host, smtp_port, smtp_username, smtp_password,
                       referral_digest_frequency, last_referral_digest_sent_at
                FROM notification_setting
                WHERE deleted = 0 AND referral_digest_enabled = TRUE
                  AND recipient_email IS NOT NULL AND btrim(recipient_email) <> ''
                """);
        for (Map<String, Object> row : rows) {
            long tenantId = number(row.get("tenant_id"));
            String frequency = "DAILY".equalsIgnoreCase(str(row.get("referral_digest_frequency"))) ? "DAILY" : "WEEKLY";
            if (!isDue(frequency, (Timestamp) row.get("last_referral_digest_sent_at"))) {
                continue;
            }
            String to = str(row.get("recipient_email"));
            try {
                NotificationSettingEntity smtp = smtpEntity(row);
                String subject = "【" + brandName(tenantId) + "】AI 流量归因" + ("DAILY".equals(frequency) ? "日报" : "周报") + " · " + period(frequency);
                boolean sent = mailService.sendAlertEmail(to, subject, buildHtml(tenantId, frequency), smtp);
                if (sent) {
                    jdbcTemplate.update("""
                            UPDATE notification_setting SET last_referral_digest_sent_at = NOW(), updated_at = NOW()
                            WHERE tenant_id = ? AND user_id = ?
                            """, tenantId, row.get("user_id"));
                    log.info("AI 归因{}已发送 tenant={}, to={}", frequency, tenantId, to);
                }
            } catch (Exception e) {
                log.warn("AI 归因摘要发送失败 tenant={}, to={}, error={}", tenantId, to, e.getMessage());
            }
        }
    }

    // ─── 摘要构建 ────────────────────────────────────────

    String buildHtml(Long tenantId, String frequency) {
        int days = "DAILY".equals(frequency) ? 1 : 7;
        ReferralOverviewResponse overview = referralService.getOverviewForTenant(tenantId, days);
        List<AttributionKeywordItem> keywords = referralService.getKeywordAttributionForTenant(tenantId, days);
        ReferralTotals totals = overview.totals();
        List<ReferralPlatformItem> platforms = overview.platforms();
        ReferralPlatformItem topPlatform = platforms.stream()
                .max(Comparator.comparingLong(ReferralPlatformItem::sessions)).orElse(null);
        AttributionKeywordItem topKeyword = keywords.stream()
                .max(Comparator.comparing(AttributionKeywordItem::conversionValue,
                        Comparator.nullsFirst(BigDecimal::compareTo))).orElse(null);
        String brand = brandName(tenantId);
        String highlight = buildHighlight(totals, topPlatform, topKeyword);
        String keywordHtml = buildKeywordHtml(keywords);
        return digestHtml(brand, period(frequency), totals, highlight, keywordHtml);
    }

    private String buildHighlight(ReferralTotals totals, ReferralPlatformItem topPlatform, AttributionKeywordItem topKeyword) {
        StringBuilder sb = new StringBuilder();
        if (totals.aiSessions() > 0) {
            sb.append("本期 AI 引用带来 ").append(totals.aiSessions()).append(" 次会话、")
                    .append(totals.conversions()).append(" 次转化");
            if (totals.conversionValue().signum() > 0) {
                sb.append("，归因金额 ¥").append(totals.conversionValue().stripTrailingZeros().toPlainString());
            }
            sb.append("，转化率 ").append(totals.conversionRate().stripTrailingZeros().toPlainString()).append("%。");
        } else {
            sb.append("本期暂未检测到 AI 引用流量，可发布优质内容并确认归因接入状态。");
        }
        if (topPlatform != null && topPlatform.sessions() > 0) {
            sb.append("主要来源是 ").append(topPlatform.name()).append("（").append(topPlatform.sessions()).append(" 次会话）。");
        }
        if (topKeyword != null && topKeyword.conversionValue().signum() > 0) {
            sb.append("高价值关键词「").append(topKeyword.keyword()).append("」带来转化金额 ¥")
                    .append(topKeyword.conversionValue().stripTrailingZeros().toPlainString()).append("。");
        }
        return sb.toString();
    }

    private String buildKeywordHtml(List<AttributionKeywordItem> keywords) {
        StringBuilder sb = new StringBuilder();
        List<AttributionKeywordItem> top = keywords.stream()
                .sorted(Comparator.comparing(AttributionKeywordItem::conversionValue,
                        Comparator.nullsFirst(BigDecimal::compareTo)).reversed())
                .limit(3).toList();
        if (top.isEmpty()) {
            return "";
        }
        sb.append("<table style=\"width:100%;border-collapse:collapse;margin-bottom:16px;font-size:13px;\">");
        sb.append("<tr style=\"color:#6b7280;text-align:left;\"><th style=\"padding:6px 12px;\">关键词</th><th style=\"padding:6px 12px;\">会话</th><th style=\"padding:6px 12px;\">转化</th><th style=\"padding:6px 12px;text-align:right;\">金额</th></tr>");
        for (AttributionKeywordItem k : top) {
            sb.append("<tr style=\"border-top:1px solid #f1f5f9;\">")
                    .append("<td style=\"padding:6px 12px;\">").append(esc(k.keyword())).append("</td>")
                    .append("<td style=\"padding:6px 12px;\">").append(k.sessions()).append("</td>")
                    .append("<td style=\"padding:6px 12px;\">").append(k.conversions()).append("</td>")
                    .append("<td style=\"padding:6px 12px;text-align:right;font-weight:600;\">¥")
                    .append(k.conversionValue().stripTrailingZeros().toPlainString()).append("</td></tr>");
        }
        sb.append("</table>");
        return sb.toString();
    }

    private String digestHtml(String brand, String period, ReferralTotals totals, String highlight, String keywordHtml) {
        String value = totals.conversionValue().stripTrailingZeros().toPlainString();
        return """
            <!DOCTYPE html>
            <html>
            <head><meta charset="UTF-8"></head>
            <body style="font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; background: #f5f5f5; margin: 0; padding: 20px;">
              <div style="max-width: 640px; margin: 0 auto; background: #fff; border-radius: 12px; overflow: hidden; box-shadow: 0 2px 8px rgba(0,0,0,0.08);">
                <div style="background: linear-gradient(135deg, #4338ca, #7c3aed); padding: 24px; color: #fff;">
                  <h1 style="margin: 0 0 4px; font-size: 20px;">%s · AI 流量归因摘要</h1>
                  <p style="margin: 0; font-size: 13px; opacity: 0.85;">统计周期：%s</p>
                </div>
                <div style="padding: 24px;">
                  <table style="width: 100%%; border-collapse: collapse; margin-bottom: 20px;">
                    <tr>
                      <td style="padding: 10px; background: #eef2ff; border-radius: 8px; text-align: center; width: 25%%;">
                        <div style="font-size: 12px; color: #64748b;">AI 会话</div>
                        <div style="font-size: 20px; font-weight: 700; color: #4338ca;">%s</div>
                      </td>
                      <td style="width: 10px;"></td>
                      <td style="padding: 10px; background: #eef2ff; border-radius: 8px; text-align: center; width: 25%%;">
                        <div style="font-size: 12px; color: #64748b;">转化</div>
                        <div style="font-size: 20px; font-weight: 700; color: #4338ca;">%s 次</div>
                        <div style="font-size: 11px; color: #64748b;">转化率 %s%%</div>
                      </td>
                      <td style="width: 10px;"></td>
                      <td style="padding: 10px; background: #eef2ff; border-radius: 8px; text-align: center; width: 25%%;">
                        <div style="font-size: 12px; color: #64748b;">归因金额</div>
                        <div style="font-size: 20px; font-weight: 700; color: #4338ca;">¥%s</div>
                      </td>
                    </tr>
                  </table>
                  <div style="border-left: 3px solid #7c3aed; padding: 12px 16px; background: #faf5ff; border-radius: 0 8px 8px 0; margin-bottom: 16px;">
                    <p style="margin: 0; color: #4b5563; line-height: 1.7; font-size: 13px;">%s</p>
                  </div>
                  %s
                  <a href="http://www.lingquegeo.com/workspace/referral" style="display: inline-block; padding: 10px 24px; background: #4338ca; color: #fff; text-decoration: none; border-radius: 8px; font-weight: 500;">查看归因详情</a>
                  <p style="margin-top: 24px; font-size: 12px; color: #9ca3af; text-align: center;">此邮件由灵雀 GEO 增长平台自动发送，可在「AI 流量归因 → 数据订阅」中关闭</p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(brand, period, totals.aiSessions(), totals.conversions(),
                totals.conversionRate().stripTrailingZeros().toPlainString(), value, highlight,
                keywordHtml == null || keywordHtml.isBlank() ? "" : keywordHtml);
    }

    // ─── 内部工具 ────────────────────────────────────────

    private ReferralDigestSetting querySetting(Long tenantId, Long userId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT referral_digest_enabled, referral_digest_frequency, recipient_email
                FROM notification_setting
                WHERE tenant_id = ? AND user_id = ? AND deleted = 0
                LIMIT 1
                """, tenantId, userId);
        if (rows.isEmpty()) {
            return new ReferralDigestSetting(false, "WEEKLY", null);
        }
        Map<String, Object> row = rows.get(0);
        boolean enabled = Boolean.TRUE.equals(row.get("referral_digest_enabled"));
        String frequency = "DAILY".equalsIgnoreCase(str(row.get("referral_digest_frequency"))) ? "DAILY" : "WEEKLY";
        return new ReferralDigestSetting(enabled, frequency, str(row.get("recipient_email")));
    }

    private NotificationSettingEntity smtpEntity(Long tenantId, Long userId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT smtp_host, smtp_port, smtp_username, smtp_password
                FROM notification_setting WHERE tenant_id = ? AND user_id = ? AND deleted = 0 LIMIT 1
                """, tenantId, userId);
        return rows.isEmpty() ? new NotificationSettingEntity() : smtpEntity(rows.get(0));
    }

    private NotificationSettingEntity smtpEntity(Map<String, Object> row) {
        NotificationSettingEntity entity = new NotificationSettingEntity();
        entity.setSmtpHost(str(row.get("smtp_host")));
        entity.setSmtpPort(row.get("smtp_port") == null ? null : ((Number) row.get("smtp_port")).intValue());
        entity.setSmtpUsername(str(row.get("smtp_username")));
        entity.setSmtpPassword(str(row.get("smtp_password")));
        return entity;
    }

    private boolean isDue(String frequency, Timestamp last) {
        if (last == null) return true;
        Instant now = Instant.now();
        if ("DAILY".equals(frequency)) {
            return last.toInstant().isBefore(now.minus(1, ChronoUnit.DAYS));
        }
        return last.toInstant().isBefore(now.minus(7, ChronoUnit.DAYS));
    }

    private String normalizeFrequency(String value) {
        if (value != null && value.toUpperCase(Locale.ROOT).startsWith("DAIL")) return "DAILY";
        return "WEEKLY";
    }

    private String brandName(Long tenantId) {
        try {
            String name = jdbcTemplate.queryForObject(
                    "SELECT name FROM tenant WHERE id = ?", String.class, tenantId);
            return name == null || name.isBlank() ? "品牌" : name;
        } catch (Exception e) {
            return "品牌";
        }
    }

    private String period(String frequency) {
        LocalDateTime now = LocalDateTime.now();
        if ("DAILY".equals(frequency)) {
            return now.toLocalDate().toString();
        }
        return now.minusDays(6).toLocalDate() + " ~ " + now.toLocalDate();
    }

    private String esc(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private String str(Object value) { return value == null ? null : String.valueOf(value); }
    private long number(Object value) {
        return value instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(value));
    }
}
