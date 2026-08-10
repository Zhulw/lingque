package com.lingque.geo.acquisition.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AcquisitionService {
    private static final List<String> TYPES = List.of("keyword", "local", "industry", "watchlist");
    private static final List<String> PLATFORMS = List.of("douyin", "kuaishou", "xiaohongshu", "wechat_channels");
    private final JdbcTemplate jdbc;
    private final TenantGuard tenantGuard;

    public AcquisitionService(JdbcTemplate jdbc, TenantGuard tenantGuard) {
        this.jdbc = jdbc;
        this.tenantGuard = tenantGuard;
    }

    public record CampaignRequest(
            @NotBlank @Size(max = 160) String name,
            @NotBlank String type,
            @NotBlank String platform,
            @Size(max = 2000) String keywords,
            @Size(max = 80) String city,
            @Min(1) @Max(50) Integer radiusKm,
            @Size(max = 160) String targetIndustry,
            @Size(max = 4000) String watchAccounts,
            @Size(max = 4000) String messageTemplate,
            Boolean autoReplyEnabled) {}

    public record CampaignItem(long id, String name, String type, String platform, String keywords,
            String city, Integer radiusKm, String targetIndustry, String watchAccounts,
            String messageTemplate, boolean autoReplyEnabled, String status, String createdAt) {}

    public record LeadImportRequest(
            @NotNull Long campaignId,
            @NotBlank String platform,
            @NotBlank String sourceType,
            @Size(max = 1000) String sourceUrl,
            @Size(max = 160) String publicHandle,
            @Size(max = 160) String displayName,
            @NotBlank @Size(max = 4000) String publicContent) {}

    public record LeadItem(long id, long campaignId, String campaignName, String platform, String sourceType,
            String sourceUrl, String publicHandle, String displayName, String publicContent,
            int intentScore, String intentLevel, String intentReason, String outreachStatus,
            String consentStatus, String createdAt) {}

    public record OutreachRequest(@NotBlank @Size(max = 2000) String content) {}
    public record PlatformCapability(String platform, String label, String status, String note) {}
    public record Overview(long campaignCount, long activeCampaignCount, long leadCount, long highIntentCount,
            long approvedCount, long repliedCount, List<CampaignItem> campaigns, List<LeadItem> leads,
            List<PlatformCapability> platforms) {}

    public Overview overview() {
        long tenantId = tenantGuard.requireTenantId();
        return new Overview(
                count("SELECT COUNT(*) FROM acquisition_campaign WHERE tenant_id = ?", tenantId),
                count("SELECT COUNT(*) FROM acquisition_campaign WHERE tenant_id = ? AND status = 'active'", tenantId),
                count("SELECT COUNT(*) FROM acquisition_lead WHERE tenant_id = ?", tenantId),
                count("SELECT COUNT(*) FROM acquisition_lead WHERE tenant_id = ? AND intent_level = 'high'", tenantId),
                count("SELECT COUNT(*) FROM acquisition_lead WHERE tenant_id = ? AND outreach_status IN ('approved','replied')", tenantId),
                count("SELECT COUNT(*) FROM acquisition_lead WHERE tenant_id = ? AND outreach_status = 'replied'", tenantId),
                campaigns(), leads(), platformCapabilities());
    }

    public List<CampaignItem> campaigns() {
        long tenantId = tenantGuard.requireTenantId();
        return jdbc.query("SELECT * FROM acquisition_campaign WHERE tenant_id = ? ORDER BY created_at DESC LIMIT 100",
                this::mapCampaign, tenantId);
    }

    public List<LeadItem> leads() {
        long tenantId = tenantGuard.requireTenantId();
        return jdbc.query("""
                SELECT l.*, c.name AS campaign_name FROM acquisition_lead l
                JOIN acquisition_campaign c ON c.id = l.campaign_id AND c.tenant_id = l.tenant_id
                WHERE l.tenant_id = ? ORDER BY l.intent_score DESC, l.created_at DESC LIMIT 200
                """, this::mapLead, tenantId);
    }

    @Transactional
    public CampaignItem createCampaign(CampaignRequest request) {
        long tenantId = tenantGuard.requireTenantId();
        String type = allowed(request.type(), TYPES, "获客类型不支持");
        String platform = allowed(request.platform(), PLATFORMS, "平台不支持");
        validateCampaign(type, request);
        Long id = jdbc.queryForObject("""
                INSERT INTO acquisition_campaign
                  (tenant_id, created_by, name, campaign_type, platform, keywords, city, radius_km,
                   target_industry, watch_accounts, message_template, auto_reply_enabled, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'draft') RETURNING id
                """, Long.class, tenantId, tenantGuard.requireUserId(), request.name().trim(), type, platform,
                clean(request.keywords()), clean(request.city()), request.radiusKm(), clean(request.targetIndustry()),
                clean(request.watchAccounts()), clean(request.messageTemplate()), Boolean.TRUE.equals(request.autoReplyEnabled()));
        return findCampaign(tenantId, id);
    }

    @Transactional
    public CampaignItem setCampaignStatus(long id, String status) {
        long tenantId = tenantGuard.requireTenantId();
        String normalized = allowed(status, List.of("draft", "active", "paused", "archived"), "任务状态不支持");
        if ("active".equals(normalized)) {
            String platform = jdbc.query("SELECT platform FROM acquisition_campaign WHERE id = ? AND tenant_id = ?",
                    rs -> rs.next() ? rs.getString(1) : null, id, tenantId);
            if (platform == null) throw new BizException("获客任务不存在");
            if (count("SELECT COUNT(*) FROM acquisition_platform_connection WHERE tenant_id = ? AND platform = ? AND status = 'connected'",
                    tenantId, platform) == 0) {
                throw new BizException("请先在集成中心完成平台官方授权，再启动获客任务");
            }
        }
        int changed = jdbc.update("UPDATE acquisition_campaign SET status = ?, updated_at = NOW() WHERE id = ? AND tenant_id = ?",
                normalized, id, tenantId);
        if (changed == 0) throw new BizException("获客任务不存在");
        return findCampaign(tenantId, id);
    }

    @Transactional
    public LeadItem importAuthorizedLead(LeadImportRequest request) {
        long tenantId = tenantGuard.requireTenantId();
        String platform = allowed(request.platform(), PLATFORMS, "平台不支持");
        if (count("SELECT COUNT(*) FROM acquisition_campaign WHERE id = ? AND tenant_id = ?", request.campaignId(), tenantId) == 0) {
            throw new BizException("获客任务不存在");
        }
        Intent intent = scoreIntent(request.publicContent());
        Long id = jdbc.queryForObject("""
                INSERT INTO acquisition_lead
                  (tenant_id, campaign_id, platform, source_type, source_url, public_handle, display_name,
                   public_content, intent_score, intent_level, intent_reason)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, tenantId, request.campaignId(), platform, clean(request.sourceType()),
                clean(request.sourceUrl()), clean(request.publicHandle()), clean(request.displayName()),
                request.publicContent().trim(), intent.score(), intent.level(), intent.reason());
        return findLead(tenantId, id);
    }

    @Transactional
    public LeadItem approveOutreach(long leadId, OutreachRequest request) {
        long tenantId = tenantGuard.requireTenantId();
        int changed = jdbc.update("""
                UPDATE acquisition_lead SET outreach_status = 'approved', updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND outreach_status IN ('pending_review','draft')
                """, leadId, tenantId);
        if (changed == 0) throw new BizException("线索不存在或当前状态不可审批");
        jdbc.update("""
                INSERT INTO acquisition_touchpoint
                  (tenant_id, lead_id, direction, channel, content, status, approved_by)
                VALUES (?, ?, 'outbound', 'platform_dm', ?, 'approved', ?)
                """, tenantId, leadId, request.content().trim(), tenantGuard.requireUserId());
        return findLead(tenantId, leadId);
    }

    private List<PlatformCapability> platformCapabilities() {
        return List.of(
                new PlatformCapability("douyin", "抖音", "available", "已开放官方应用授权入口，支持申请搜索、评论与企业号消息能力"),
                new PlatformCapability("kuaishou", "快手", "available", "已开放快手开放平台应用接入，授权后启用商家互动能力"),
                new PlatformCapability("xiaohongshu", "小红书", "available", "已开放小红书官方开放能力或服务商授权接入"),
                new PlatformCapability("wechat_channels", "微信视频号", "available", "已开放企业微信与视频号合规客服链路接入"));
    }

    private void validateCampaign(String type, CampaignRequest request) {
        if ("keyword".equals(type) && clean(request.keywords()) == null) throw new BizException("请填写行业关键词");
        if ("local".equals(type) && (clean(request.city()) == null || request.radiusKm() == null)) throw new BizException("请填写城市和覆盖半径");
        if ("industry".equals(type) && clean(request.targetIndustry()) == null) throw new BizException("请填写目标行业");
        if ("watchlist".equals(type) && clean(request.watchAccounts()) == null) throw new BizException("请填写需要监控的授权账号");
    }

    private record Intent(int score, String level, String reason) {}
    private Intent scoreIntent(String content) {
        String text = content == null ? "" : content.toLowerCase(Locale.ROOT);
        int score = 20;
        StringBuilder reason = new StringBuilder("公开互动信号");
        for (String word : List.of("价格", "多少钱", "怎么联系", "地址", "电话", "微信", "购买", "想要", "需要", "合作", "加盟", "代理", "报价")) {
            if (text.contains(word)) { score += 8; reason.append(" · ").append(word); }
        }
        score = Math.min(98, score);
        String level = score >= 68 ? "high" : score >= 42 ? "medium" : "low";
        return new Intent(score, level, reason.toString());
    }

    private long count(String sql, Object... args) {
        Long value = jdbc.queryForObject(sql, Long.class, args);
        return value == null ? 0 : value;
    }
    private CampaignItem findCampaign(long tenantId, long id) {
        List<CampaignItem> rows = jdbc.query("SELECT * FROM acquisition_campaign WHERE tenant_id = ? AND id = ?", this::mapCampaign, tenantId, id);
        if (rows.isEmpty()) throw new BizException("获客任务不存在");
        return rows.getFirst();
    }
    private LeadItem findLead(long tenantId, long id) {
        List<LeadItem> rows = jdbc.query("""
                SELECT l.*, c.name AS campaign_name FROM acquisition_lead l JOIN acquisition_campaign c ON c.id = l.campaign_id
                WHERE l.tenant_id = ? AND l.id = ?
                """, this::mapLead, tenantId, id);
        if (rows.isEmpty()) throw new BizException("线索不存在");
        return rows.getFirst();
    }
    private CampaignItem mapCampaign(ResultSet rs, int row) throws SQLException {
        return new CampaignItem(rs.getLong("id"), rs.getString("name"), rs.getString("campaign_type"), rs.getString("platform"),
                rs.getString("keywords"), rs.getString("city"), (Integer) rs.getObject("radius_km"), rs.getString("target_industry"),
                rs.getString("watch_accounts"), rs.getString("message_template"), rs.getBoolean("auto_reply_enabled"),
                rs.getString("status"), time(rs.getTimestamp("created_at")));
    }
    private LeadItem mapLead(ResultSet rs, int row) throws SQLException {
        return new LeadItem(rs.getLong("id"), rs.getLong("campaign_id"), rs.getString("campaign_name"), rs.getString("platform"),
                rs.getString("source_type"), rs.getString("source_url"), rs.getString("public_handle"), rs.getString("display_name"),
                rs.getString("public_content"), rs.getInt("intent_score"), rs.getString("intent_level"), rs.getString("intent_reason"),
                rs.getString("outreach_status"), rs.getString("consent_status"), time(rs.getTimestamp("created_at")));
    }
    private String time(Timestamp value) { return value == null ? null : value.toInstant().atOffset(OffsetDateTime.now().getOffset()).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME); }
    private String allowed(String value, List<String> allowed, String error) {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (!allowed.contains(normalized)) throw new BizException(error);
        return normalized;
    }
    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
