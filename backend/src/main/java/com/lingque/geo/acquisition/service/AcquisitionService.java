package com.lingque.geo.acquisition.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AcquisitionService {
    private static final Logger logger = LoggerFactory.getLogger(AcquisitionService.class);
    private static final List<String> TYPES = List.of("keyword", "local", "industry", "watchlist");
    private static final List<String> PLATFORMS = List.of("douyin", "kuaishou", "xiaohongshu", "wechat_channels");
    private static final int OUTREACH_SCRIPT_COUNT = 3;
    private final JdbcTemplate jdbc;
    private final TenantGuard tenantGuard;
    private final AiGateway aiGateway;
    private final ObjectMapper objectMapper;

    public AcquisitionService(JdbcTemplate jdbc, TenantGuard tenantGuard, AiGateway aiGateway, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.tenantGuard = tenantGuard;
        this.aiGateway = aiGateway;
        this.objectMapper = objectMapper;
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
    public record OutreachScriptRequest(@Size(max = 500) String intention) {}
    public record OutreachScripts(List<String> scripts) {}
    public record LeadReanalyzeResult(int intentScore, String intentLevel, String intentReason) {}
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

    /**
     * AI 生成 3 条候选建联话术。AI 调用或解析失败时降级为本地模板话术，保证始终可用。
     */
    public OutreachScripts generateOutreachScripts(long leadId, OutreachScriptRequest request) {
        long tenantId = tenantGuard.requireTenantId();
        LeadItem lead = findLead(tenantId, leadId);
        String brandName = brandName(tenantId, lead);
        String intention = request == null ? null : clean(request.intention());
        try {
            String system = """
                    你是企业私域获客的合规运营专家。请为下面的客户线索生成 3 条候选建联话术。
                    要求：
                    1. 每条 60-120 字，中文，语气合规、友好、自然；
                    2. 结合客户公开互动内容做个性化开场，体现对客户需求的理解；
                    3. 不得承诺虚假效果、不得夸大收益，不得含绝对化用语；
                    4. 不得诱导用户回复（如"回复即送礼"）、不得索取联系方式或引导加微信；
                    5. 保持企业品牌名的自然出现，发送前由人工确认。
                    只输出一个合法 JSON 对象，格式为 {"scripts": ["话术1", "话术2", "话术3"]}，不要输出任何其他文字或 markdown 标记。""";
            String prompt = "企业品牌名：" + brandName
                    + "\n客户公开互动内容：" + lead.publicContent()
                    + "\n客户展示名：" + (lead.displayName() == null ? "" : lead.displayName())
                    + "\n线索意向：" + lead.intentLevel() + "（评分 " + lead.intentScore() + "，"
                    + (lead.intentReason() == null ? "" : lead.intentReason()) + "）"
                    + "\n补充意图说明：" + (intention == null ? "无" : intention);
            AiChatResponse response = aiGateway.invoke(tenantId, AiScenario.ASSISTANT,
                    new AiChatRequest(system, prompt, Map.of("temperature", 0.7))
                            .withTraceId("acquisition-outreach-" + leadId));
            return fillScripts(parseScripts(response.answer()), brandName, lead);
        } catch (Exception e) {
            logger.warn("AI 建联话术生成失败，已降级为本地模板: leadId={}, errorType={}",
                    leadId, e.getClass().getSimpleName());
            return fillScripts(List.of(), brandName, lead);
        }
    }

    /**
     * AI 意向重分析：保留规则评分，用 AI 对公开内容做语义意图研判补充理由；
     * 规则无命中且 AI 判定高意向时，将评分提升至 60 以上。AI 调用失败时静默保留原评分。
     */
    public LeadReanalyzeResult reanalyzeLead(long leadId) {
        long tenantId = tenantGuard.requireTenantId();
        LeadItem lead = findLead(tenantId, leadId);
        Intent rule = scoreIntent(lead.publicContent());
        boolean ruleMissed = rule.score() <= 20;
        boolean needAi = lead.intentReason() == null || lead.intentReason().isBlank() || ruleMissed;
        if (!needAi) {
            return new LeadReanalyzeResult(lead.intentScore(), lead.intentLevel(), lead.intentReason());
        }
        try {
            String system = """
                    你是企业获客线索的意向研判专家。请根据客户在公开渠道发布的内容，判断其真实采购意向。
                    只输出一个合法 JSON 对象：{"intent": "high|medium|low", "category": "采购意向|仅了解|无关", "confidence": 0.0 到 1.0 之间的小数}。
                    intent 含义：high=明确采购/合作需求，medium=有潜在需求但信号不明确，low=仅了解或无关。
                    必须基于内容语义判断，不得臆测，不得输出任何其他文字或 markdown 标记。""";
            String prompt = "客户公开互动内容：" + lead.publicContent()
                    + "\n客户展示名：" + (lead.displayName() == null ? "" : lead.displayName())
                    + "\n现有规则评分：" + lead.intentScore() + "（" + lead.intentLevel() + "）";
            AiChatResponse response = aiGateway.invoke(tenantId, AiScenario.ASSISTANT,
                    new AiChatRequest(system, prompt, Map.of("temperature", 0.2))
                            .withTraceId("acquisition-reanalyze-" + leadId));
            JsonNode root = objectMapper.readTree(stripJsonFence(response.answer()));
            String aiIntent = root.path("intent").asText("").trim().toLowerCase(Locale.ROOT);
            String category = root.path("category").asText("").trim();
            double confidence = root.path("confidence").asDouble(0);
            int score = rule.score();
            if (ruleMissed && "high".equals(aiIntent)) {
                score = Math.max(score, 70);
            }
            String reason = rule.reason();
            if (!aiIntent.isEmpty()) {
                String levelLabel = switch (aiIntent) {
                    case "high" -> "高意向";
                    case "medium" -> "中意向";
                    default -> "低意向";
                };
                reason = reason + " · AI 语义研判：" + levelLabel
                        + (category.isBlank() ? "" : "（" + category + "）")
                        + (confidence > 0 ? "，置信度 " + Math.round(confidence * 100) + "%" : "");
            }
            score = Math.min(98, score);
            String level = score >= 68 ? "high" : score >= 42 ? "medium" : "low";
            jdbc.update("""
                    UPDATE acquisition_lead SET intent_score = ?, intent_level = ?, intent_reason = ?, updated_at = NOW()
                    WHERE id = ? AND tenant_id = ?
                    """, score, level, reason, leadId, tenantId);
            return new LeadReanalyzeResult(score, level, reason);
        } catch (Exception e) {
            logger.warn("AI 意向重分析失败，保留原评分: leadId={}, errorType={}",
                    leadId, e.getClass().getSimpleName());
            return new LeadReanalyzeResult(lead.intentScore(), lead.intentLevel(), lead.intentReason());
        }
    }

    private List<String> parseScripts(String answer) {
        if (answer == null || answer.isBlank()) return List.of();
        try {
            JsonNode root = objectMapper.readTree(stripJsonFence(answer));
            JsonNode arr = root.path("scripts");
            List<String> scripts = new ArrayList<>();
            if (arr.isArray()) {
                for (JsonNode node : arr) {
                    if (scripts.size() >= OUTREACH_SCRIPT_COUNT) break;
                    String script = node.asText("").trim();
                    if (!script.isBlank()) scripts.add(script);
                }
            }
            return scripts;
        } catch (Exception e) {
            logger.debug("AI 话术响应解析失败: {}", e.getMessage());
            return List.of();
        }
    }

    private String stripJsonFence(String answer) {
        String json = answer == null ? "" : answer.trim();
        if (json.startsWith("```")) {
            int firstLine = json.indexOf('\n');
            if (firstLine > 0) json = json.substring(firstLine + 1);
            if (json.endsWith("```")) json = json.substring(0, json.length() - 3);
        }
        return json.trim();
    }

    private OutreachScripts fillScripts(List<String> scripts, String brandName, LeadItem lead) {
        List<String> result = new ArrayList<>(scripts);
        List<String> fallback = fallbackScripts(brandName, lead);
        for (String script : fallback) {
            if (result.size() >= OUTREACH_SCRIPT_COUNT) break;
            if (!result.contains(script)) result.add(script);
        }
        return new OutreachScripts(result.subList(0, Math.min(OUTREACH_SCRIPT_COUNT, result.size())));
    }

    private List<String> fallbackScripts(String brandName, LeadItem lead) {
        String snippet = lead.publicContent();
        if (snippet != null && snippet.length() > 60) snippet = snippet.substring(0, 60);
        String brand = brandName == null || brandName.isBlank() ? "我们" : brandName;
        String display = lead.displayName() == null || lead.displayName().isBlank() ? "你好" : lead.displayName();
        String signal = snippet == null || snippet.isBlank() ? "你在公开内容中的分享" : "你提到的" + "“" + snippet + "”";
        return List.of(
                display + "，你好。看到" + signal + "，感觉你正在关注相关的事情。如果你愿意，我可以在这里补充一份相关资料供你参考，内容由人工确认后发送。",
                display + "，你好。注意到" + signal + "，我们对这个话题有一些公开的整理和资料。如有需要，欢迎随时告诉我，我会如实介绍，不夸大任何效果。",
                display + "，你好。近期看到你发布的公开内容比较关注" + (snippet == null ? "相关话题" : "这个话题") + "。" + brand + "正好有对应的信息可以分享，如果你有兴趣，可以进一步交流，全程可人工确认。");
    }

    private String brandName(long tenantId, LeadItem lead) {
        List<String> names = jdbc.query("""
                SELECT brand_name FROM brand_profile
                WHERE tenant_id = ? AND deleted = 0 ORDER BY updated_at DESC LIMIT 1
                """, (rs, row) -> rs.getString(1), tenantId);
        if (!names.isEmpty() && names.getFirst() != null && !names.getFirst().isBlank()) return names.getFirst();
        return clean(lead.campaignName()) == null ? "本企业" : lead.campaignName();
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
