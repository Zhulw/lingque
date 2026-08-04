package com.lingque.geo.referral.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralArticleItem;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralOverviewResponse;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralPlatformItem;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralTotals;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralTrackRequest;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralTrendPoint;
import com.lingque.geo.referral.entity.AiReferralEventEntity;
import com.lingque.geo.referral.entity.AiReferralSessionEntity;
import com.lingque.geo.referral.mapper.AiReferralEventMapper;
import com.lingque.geo.referral.mapper.AiReferralSessionMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** AI Referral：采集 AI 引用带来的落地页访问/会话/转化，并与可见度指标分开呈现 */
@Service
public class AiReferralService {

    private static final Logger log = LoggerFactory.getLogger(AiReferralService.class);

    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 已知 AI 平台：域名片段（小写包含匹配）→ 平台码 */
    private static final Map<String, String> AI_PLATFORM_DOMAINS = Map.ofEntries(
            Map.entry("deepseek.com", "deepseek"),
            Map.entry("chat.deepseek.com", "deepseek"),
            Map.entry("doubao.com", "doubao"),
            Map.entry("yuanbao.tencent.com", "hunyuan"),
            Map.entry("tongyi.aliyun.com", "qwen"),
            Map.entry("qianwen.aliyun.com", "qwen"),
            Map.entry("ask.tongyi.com", "qwen"),
            Map.entry("kimi.moonshot.cn", "kimi"),
            Map.entry("kimi.com", "kimi"),
            Map.entry("yiyan.baidu.com", "baidu"),
            Map.entry("erniebot.com", "baidu"),
            Map.entry("chat.openai.com", "chatgpt"),
            Map.entry("chatgpt.com", "chatgpt"),
            Map.entry("openai.com", "chatgpt"),
            Map.entry("gemini.google.com", "gemini"),
            Map.entry("bard.google.com", "gemini"),
            Map.entry("aistudio.google.com", "gemini"),
            Map.entry("perplexity.ai", "perplexity"),
            Map.entry("claude.ai", "claude"),
            Map.entry("claude.com", "claude"),
            Map.entry("copilot.microsoft.com", "copilot"),
            Map.entry("chat.bing.com", "copilot"),
            Map.entry("bing.com", "copilot"),
            Map.entry("meta.ai", "meta_ai"),
            Map.entry("grok.com", "grok"),
            Map.entry("x.ai", "grok"),
            Map.entry("chatglm.cn", "zhipu"),
            Map.entry("maas.aminer.cn", "zhipu"),
            Map.entry("moonshot.cn", "kimi")
    );

    /** 平台展示名 */
    private static final Map<String, String> PLATFORM_NAMES = Map.ofEntries(
            Map.entry("deepseek", "DeepSeek"),
            Map.entry("doubao", "豆包"),
            Map.entry("qwen", "通义千问"),
            Map.entry("kimi", "Kimi"),
            Map.entry("baidu", "文心一言"),
            Map.entry("hunyuan", "腾讯元宝"),
            Map.entry("chatgpt", "ChatGPT"),
            Map.entry("gemini", "Gemini"),
            Map.entry("perplexity", "Perplexity"),
            Map.entry("claude", "Claude"),
            Map.entry("copilot", "Copilot"),
            Map.entry("meta_ai", "Meta AI"),
            Map.entry("grok", "Grok"),
            Map.entry("zhipu", "智谱清言"),
            Map.entry("other", "其他来源"),
            Map.entry("direct", "直接访问")
    );

    private final JdbcTemplate jdbcTemplate;
    private final AiReferralEventMapper eventMapper;
    private final AiReferralSessionMapper sessionMapper;
    private final TenantGuard tenantGuard;

    public AiReferralService(JdbcTemplate jdbcTemplate,
                             AiReferralEventMapper eventMapper,
                             AiReferralSessionMapper sessionMapper,
                             TenantGuard tenantGuard) {
        this.jdbcTemplate = jdbcTemplate;
        this.eventMapper = eventMapper;
        this.sessionMapper = sessionMapper;
        this.tenantGuard = tenantGuard;
    }

    // ─── 埋点采集（公开接口） ────────────────────────────

    @Transactional
    public void track(ReferralTrackRequest request, String ip, String userAgent) {
        if (request == null || request.articleId() == null) return;
        String sessionId = trim(request.sessionId(), 80);
        if (sessionId.isBlank()) return;

        Long tenantId = resolveTenant(request.articleId());
        if (tenantId == null) return;

        PlatformInfo platform = classify(request.referer(), request.source());
        String eventType = "conversion".equals(request.eventType()) ? "conversion" : "pageview";
        OffsetDateTime now = OffsetDateTime.now();

        // 会话聚合：不存在则新建，已存在则更新浏览数/转化状态
        AiReferralSessionEntity session = sessionMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AiReferralSessionEntity>()
                        .eq(AiReferralSessionEntity::getTenantId, tenantId)
                        .eq(AiReferralSessionEntity::getSessionId, sessionId));
        if (session == null) {
            session = new AiReferralSessionEntity();
            session.setTenantId(tenantId);
            session.setSessionId(sessionId);
            session.setArticleId(request.articleId());
            session.setPlatformCode(platform.code());
            session.setIsAi(platform.ai());
            session.setRefererDomain(domainOf(request.referer()));
            session.setEntryPath(trim(request.pagePath(), 300));
            session.setPageviews(1);
            session.setConverted("conversion".equals(eventType));
            session.setFirstSeenAt(now);
            session.setLastSeenAt(now);
            session.setCreatedAt(now);
            sessionMapper.insert(session);
        } else {
            session.setLastSeenAt(now);
            session.setPageviews(session.getPageviews() == null ? 1 : session.getPageviews() + 1);
            if ("conversion".equals(eventType)) session.setConverted(true);
            sessionMapper.updateById(session);
        }

        // 明细事件（供按日趋势聚合）
        AiReferralEventEntity event = new AiReferralEventEntity();
        event.setTenantId(tenantId);
        event.setArticleId(request.articleId());
        event.setSessionId(sessionId);
        event.setPlatformCode(platform.code());
        event.setIsAi(platform.ai());
        event.setEventType(eventType);
        event.setEventName(trim(request.eventName(), 64));
        event.setEventValue(BigDecimal.ZERO);
        event.setRefererDomain(domainOf(request.referer()));
        event.setEntryPath(trim(request.pagePath(), 300));
        event.setUserAgent(trim(userAgent, 500));
        event.setIp(trim(ip, 64));
        event.setCreatedAt(now);
        eventMapper.insert(event);
    }

    // ─── 总览（登录后，租户隔离） ────────────────────────

    public ReferralOverviewResponse getOverview(int days) {
        Long tenantId = tenantGuard.requireTenantId();
        int safeDays = Math.max(1, Math.min(days, 90));
        OffsetDateTime since = LocalDate.now().atStartOfDay(ZoneId.systemDefault())
                .minusDays(safeDays - 1L).toOffsetDateTime();

        ReferralTotals totals = queryTotals(tenantId, since);
        List<ReferralPlatformItem> platforms = queryPlatforms(tenantId, since);
        List<ReferralTrendPoint> trend = queryTrend(tenantId, since, safeDays);
        List<ReferralArticleItem> topArticles = queryTopArticles(tenantId, since);
        return new ReferralOverviewResponse(totals, platforms, trend, topArticles);
    }

    private ReferralTotals queryTotals(Long tenantId, OffsetDateTime since) {
        Map<String, Object> row = jdbcTemplate.queryForMap("""
                SELECT
                    COUNT(*)                              AS sessions,
                    COUNT(*) FILTER (WHERE is_ai)         AS ai_sessions,
                    COALESCE(SUM(pageviews), 0)           AS pageviews,
                    COUNT(*) FILTER (WHERE converted)     AS conversions
                FROM ai_referral_session
                WHERE tenant_id = ? AND last_seen_at >= ?
                """, tenantId, Timestamp.from(since.toInstant()));
        long sessions = toLong(row.get("sessions"));
        long conversions = toLong(row.get("conversions"));
        return new ReferralTotals(
                sessions,
                toLong(row.get("ai_sessions")),
                toLong(row.get("pageviews")),
                conversions,
                percent(conversions, sessions));
    }

    private List<ReferralPlatformItem> queryPlatforms(Long tenantId, OffsetDateTime since) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT
                    platform_code                          AS code,
                    COUNT(*)                               AS sessions,
                    COALESCE(SUM(pageviews), 0)           AS pageviews,
                    COUNT(*) FILTER (WHERE converted)     AS conversions
                FROM ai_referral_session
                WHERE tenant_id = ? AND last_seen_at >= ?
                GROUP BY platform_code
                ORDER BY sessions DESC
                """, tenantId, Timestamp.from(since.toInstant()));
        long totalSessions = rows.stream().mapToLong(r -> toLong(r.get("sessions"))).sum();
        List<ReferralPlatformItem> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String code = String.valueOf(row.get("code"));
            long sessions = toLong(row.get("sessions"));
            long conversions = toLong(row.get("conversions"));
            boolean ai = isAiPlatform(code);
            items.add(new ReferralPlatformItem(
                    code,
                    PLATFORM_NAMES.getOrDefault(code, code),
                    ai,
                    sessions,
                    toLong(row.get("pageviews")),
                    conversions,
                    percent(conversions, sessions),
                    totalSessions > 0
                            ? BigDecimal.valueOf(sessions).multiply(BigDecimal.valueOf(100))
                                    .divide(BigDecimal.valueOf(totalSessions), 2, RoundingMode.HALF_UP)
                            : BigDecimal.ZERO));
        }
        return items;
    }

    private List<ReferralTrendPoint> queryTrend(Long tenantId, OffsetDateTime since, int days) {
        // 事件侧：按日统计浏览与转化
        Map<String, long[]> events = new HashMap<>();
        jdbcTemplate.query("""
                SELECT to_char(created_at, 'YYYY-MM-DD') AS d,
                       COUNT(*) FILTER (WHERE event_type = 'pageview')    AS pv,
                       COUNT(*) FILTER (WHERE event_type = 'conversion')  AS cv
                FROM ai_referral_event
                WHERE tenant_id = ? AND created_at >= ?
                GROUP BY d
                """, rs -> {
            String day = rs.getString("d");
            events.put(day, new long[]{rs.getLong("pv"), rs.getLong("cv")});
        }, tenantId, Timestamp.from(since.toInstant()));
        // 会话侧：按日统计新会话
        Map<String, Long> sessions = new HashMap<>();
        jdbcTemplate.query("""
                SELECT to_char(first_seen_at, 'YYYY-MM-DD') AS d, COUNT(*) AS cnt
                FROM ai_referral_session
                WHERE tenant_id = ? AND first_seen_at >= ?
                GROUP BY d
                """, rs -> {
            sessions.put(rs.getString("d"), rs.getLong("cnt"));
        }, tenantId, Timestamp.from(since.toInstant()));

        List<ReferralTrendPoint> trend = new ArrayList<>(days);
        for (int i = 0; i < days; i++) {
            String day = LocalDate.now().minusDays(days - 1L - i).format(DAY_FMT);
            long[] ev = events.getOrDefault(day, new long[]{0L, 0L});
            trend.add(new ReferralTrendPoint(day, ev[0], ev[1], sessions.getOrDefault(day, 0L)));
        }
        return trend;
    }

    private List<ReferralArticleItem> queryTopArticles(Long tenantId, OffsetDateTime since) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT
                    article_id                            AS article_id,
                    COUNT(*)                              AS sessions,
                    COALESCE(SUM(pageviews), 0)           AS pageviews,
                    COUNT(*) FILTER (WHERE converted)     AS conversions
                FROM ai_referral_session
                WHERE tenant_id = ? AND article_id IS NOT NULL AND last_seen_at >= ?
                GROUP BY article_id
                ORDER BY sessions DESC
                LIMIT 6
                """, tenantId, Timestamp.from(since.toInstant()));
        List<ReferralArticleItem> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            long articleId = toLong(row.get("article_id"));
            String title = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(title, '') FROM article WHERE id = ? AND deleted = 0",
                    String.class, articleId);
            items.add(new ReferralArticleItem(
                    articleId,
                    title == null ? "已删除文章" : title,
                    toLong(row.get("sessions")),
                    toLong(row.get("pageviews")),
                    toLong(row.get("conversions"))));
        }
        return items;
    }

    // ─── 辅助 ───────────────────────────────────────────

    /** 通过文章解析所属租户，仅统计已发布文章 */
    private Long resolveTenant(Long articleId) {
        try {
            List<Long> rows = jdbcTemplate.query(
                    "SELECT tenant_id FROM article WHERE id = ? AND deleted = 0 AND publish_status = 'published'",
                    (rs, rowNum) -> rs.getLong("tenant_id"),
                    articleId);
            return rows.isEmpty() ? null : rows.get(0);
        } catch (Exception e) {
            log.warn("解析文章租户失败 articleId={}", articleId, e);
            return null;
        }
    }

    record PlatformInfo(String code, boolean ai) {}

    PlatformInfo classify(String referer, String sourceOverride) {
        // 优先使用显式来源参数（AI 回答链接常会带 ?source=deepseek）
        if (sourceOverride != null && !sourceOverride.isBlank()) {
            String code = normalizePlatformCode(sourceOverride);
            return new PlatformInfo(code, isAiPlatform(code));
        }
        String host = domainOf(referer);
        if (host.isBlank()) return new PlatformInfo("direct", false);
        for (Map.Entry<String, String> entry : AI_PLATFORM_DOMAINS.entrySet()) {
            if (host.contains(entry.getKey())) {
                return new PlatformInfo(entry.getValue(), true);
            }
        }
        return new PlatformInfo("other", false);
    }

    private String normalizePlatformCode(String raw) {
        String code = raw.toLowerCase(Locale.ROOT).trim().replaceAll("[^a-z0-9_]", "");
        return isAiPlatform(code) ? code : "other";
    }

    private boolean isAiPlatform(String code) {
        if (code == null) return false;
        return switch (code) {
            case "deepseek", "doubao", "qwen", "kimi", "baidu", "hunyuan",
                 "chatgpt", "gemini", "perplexity", "claude", "copilot",
                 "meta_ai", "grok", "zhipu" -> true;
            default -> false;
        };
    }

    private String domainOf(String referer) {
        if (referer == null || referer.isBlank()) return "";
        try {
            String host = URI.create(referer).getHost();
            return host == null ? "" : host.toLowerCase(Locale.ROOT);
        } catch (Exception e) {
            return "";
        }
    }

    private String trim(String value, int max) {
        if (value == null) return null;
        String v = value.trim();
        return v.length() > max ? v.substring(0, max) : v;
    }

    private BigDecimal percent(long numerator, long denominator) {
        if (denominator <= 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(numerator).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }

    private long toLong(Object value) {
        if (value == null) return 0L;
        if (value instanceof Number n) return n.longValue();
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
