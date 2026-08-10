package com.lingque.geo.referral.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.referral.dto.ReferralDtos.AttributionFunnel;
import com.lingque.geo.referral.dto.ReferralDtos.AttributionKeywordItem;
import com.lingque.geo.referral.dto.ReferralDtos.ConversionEventItem;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralArticleItem;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralAttributionResponse;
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
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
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
        if (sessionId == null || sessionId.isBlank()) return;

        Long tenantId = resolveTenant(request.articleId());
        if (tenantId == null) return;

        String eventId = trim(request.eventId(), 96);
        if (eventId != null && !eventId.isBlank()) {
            Integer duplicateCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM ai_referral_event WHERE tenant_id = ? AND event_id = ?",
                    Integer.class,
                    tenantId,
                    eventId);
            if (duplicateCount != null && duplicateCount > 0) return;
        }

        PlatformInfo platform = classify(request.referer(), request.source());
        String eventType = "conversion".equals(request.eventType()) ? "conversion" : "pageview";
        boolean pageview = "pageview".equals(eventType);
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
            session.setPageviews(pageview ? 1 : 0);
            session.setConverted("conversion".equals(eventType));
            session.setFirstSeenAt(now);
            session.setLastSeenAt(now);
            session.setCreatedAt(now);
            sessionMapper.insert(session);
        } else {
            session.setLastSeenAt(now);
            if (pageview) {
                // 原子自增避免并发丢失计数
                jdbcTemplate.update(
                        "UPDATE ai_referral_session SET pageviews = COALESCE(pageviews, 0) + 1, last_seen_at = ?, updated_at = ? WHERE tenant_id = ? AND session_id = ?",
                        now, now, tenantId, sessionId);
            } else {
                if ("conversion".equals(eventType)) session.setConverted(true);
                sessionMapper.updateById(session);
            }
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
        event.setEventId(eventId);
        event.setEventValue(normalizeEventValue(request.eventValue(), eventType));
        event.setCurrency(normalizeCurrency(request.currency()));
        event.setOrderId(trim(request.orderId(), 96));
        event.setRefererDomain(domainOf(request.referer()));
        event.setEntryPath(trim(request.pagePath(), 300));
        event.setUserAgent(trim(userAgent, 500));
        event.setIp(hashIp(ip));
        event.setCreatedAt(now);
        try {
            eventMapper.insert(event);
        } catch (org.springframework.dao.DuplicateKeyException ignored) {
            // 并发/网络重试导致 event_id 重复：幂等忽略，保证埋点接口永不 500
        }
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
                    COUNT(*) FILTER (WHERE converted)     AS conversions,
                    COALESCE((SELECT SUM(e.event_value)
                              FROM ai_referral_event e
                              WHERE e.tenant_id = ? AND e.event_type = 'conversion'
                                AND e.currency = 'CNY'
                                AND e.created_at >= ?), 0) AS conversion_value
                FROM ai_referral_session
                WHERE tenant_id = ? AND last_seen_at >= ?
                """, tenantId, Timestamp.from(since.toInstant()),
                tenantId, Timestamp.from(since.toInstant()));
        long sessions = toLong(row.get("sessions"));
        long conversions = toLong(row.get("conversions"));
        return new ReferralTotals(
                sessions,
                toLong(row.get("ai_sessions")),
                toLong(row.get("pageviews")),
                conversions,
                percent(conversions, sessions),
                toBigDecimal(row.get("conversion_value")));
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
                    site_id                               AS site_id,
                    entry_path                            AS entry_path,
                    COUNT(*)                              AS sessions,
                    COALESCE(SUM(pageviews), 0)           AS pageviews,
                    COUNT(*) FILTER (WHERE converted)     AS conversions
                FROM ai_referral_session
                WHERE tenant_id = ? AND last_seen_at >= ?
                GROUP BY article_id, site_id, entry_path
                ORDER BY sessions DESC
                LIMIT 6
                """, tenantId, Timestamp.from(since.toInstant()));
        List<ReferralArticleItem> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Long articleId = row.get("article_id") == null ? null : toLong(row.get("article_id"));
            String title;
            if (articleId != null) {
                List<String> titles = jdbcTemplate.query(
                        "SELECT COALESCE(title, '') FROM article WHERE id = ? AND deleted = 0",
                        (rs, rowNum) -> rs.getString(1),
                        articleId);
                title = titles.isEmpty() ? "已删除文章" : titles.get(0);
            } else {
                Long siteId = row.get("site_id") == null ? null : toLong(row.get("site_id"));
                List<String> domains = siteId == null ? List.of() : jdbcTemplate.query(
                        "SELECT domain FROM ai_attribution_site WHERE id = ? AND tenant_id = ? AND deleted = 0",
                        (rs, rowNum) -> rs.getString(1),
                        siteId, tenantId);
                String domain = domains.isEmpty() ? "企业官网" : domains.get(0);
                String entryPath = row.get("entry_path") == null ? "" : String.valueOf(row.get("entry_path"));
                title = domain + (entryPath.isBlank() || "/".equals(entryPath) ? "" : entryPath);
            }
            items.add(new ReferralArticleItem(
                    articleId,
                    title == null ? "已删除文章" : title,
                    toLong(row.get("sessions")),
                    toLong(row.get("pageviews")),
                    toLong(row.get("conversions"))));
        }
        return items;
    }

    // ─── 归因报表（登录后，租户隔离） ───────────────────

    public ReferralAttributionResponse getAttribution(int days) {
        Long tenantId = tenantGuard.requireTenantId();
        int safeDays = Math.max(1, Math.min(days, 90));
        OffsetDateTime since = LocalDate.now().atStartOfDay(ZoneId.systemDefault())
                .minusDays(safeDays - 1L).toOffsetDateTime();
        return new ReferralAttributionResponse(
                queryFunnel(tenantId, since),
                queryKeywordAttribution(tenantId, since),
                queryConversionEvents(tenantId, since));
    }

    /** 转化漏斗：AI 来源 vs 全来源 的 会话→浏览→转化 */
    private AttributionFunnel queryFunnel(Long tenantId, OffsetDateTime since) {
        Map<String, Object> row = jdbcTemplate.queryForMap("""
                SELECT
                    COUNT(*) FILTER (WHERE is_ai)                            AS ai_sessions,
                    COALESCE(SUM(pageviews) FILTER (WHERE is_ai), 0)          AS ai_pageviews,
                    COUNT(*) FILTER (WHERE is_ai AND converted)              AS ai_conversions,
                    COUNT(*)                                                 AS all_sessions,
                    COALESCE(SUM(pageviews), 0)                              AS all_pageviews,
                    COUNT(*) FILTER (WHERE converted)                        AS all_conversions
                FROM ai_referral_session
                WHERE tenant_id = ? AND last_seen_at >= ?
                """, tenantId, Timestamp.from(since.toInstant()));
        long aiSessions = toLong(row.get("ai_sessions"));
        long aiConversions = toLong(row.get("ai_conversions"));
        long allSessions = toLong(row.get("all_sessions"));
        long allConversions = toLong(row.get("all_conversions"));
        return new AttributionFunnel(
                aiSessions,
                toLong(row.get("ai_pageviews")),
                aiConversions,
                percent(aiConversions, aiSessions),
                allSessions,
                toLong(row.get("all_pageviews")),
                allConversions,
                percent(allConversions, allSessions));
    }

    /** 关键词归因：用户在 AI 引擎中的提问(≈文章关键词) → 落地文章 → 会话/转化 */
    private List<AttributionKeywordItem> queryKeywordAttribution(Long tenantId, OffsetDateTime since) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT
                    btrim(unnest(string_to_array(a.keywords, ','))) AS kw,
                    COUNT(DISTINCT s.id) FILTER (WHERE s.is_ai)     AS ai_sessions,
                    COUNT(DISTINCT s.id)                            AS sessions,
                    COALESCE(SUM(s.pageviews), 0)                   AS pageviews,
                    COUNT(DISTINCT s.id) FILTER (WHERE s.converted) AS conversions
                FROM ai_referral_session s
                JOIN article a ON a.id = s.article_id AND a.deleted = 0
                WHERE s.tenant_id = ? AND s.article_id IS NOT NULL AND s.last_seen_at >= ?
                  AND a.keywords IS NOT NULL AND btrim(a.keywords) <> ''
                GROUP BY kw
                ORDER BY conversions DESC, sessions DESC
                LIMIT 20
                """, tenantId, Timestamp.from(since.toInstant()));
        List<AttributionKeywordItem> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String kw = String.valueOf(row.get("kw"));
            if (kw.isBlank()) continue;
            long sessions = toLong(row.get("sessions"));
            long conversions = toLong(row.get("conversions"));
            items.add(new AttributionKeywordItem(
                    kw,
                    toLong(row.get("ai_sessions")),
                    sessions,
                    toLong(row.get("pageviews")),
                    conversions,
                    percent(conversions, sessions)));
        }
        return items;
    }

    /** 转化明细：最近转化事件（平台/文章/事件/入口） */
    private List<ConversionEventItem> queryConversionEvents(Long tenantId, OffsetDateTime since) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT e.id, e.platform_code, e.article_id, e.event_name, e.event_value,
                       e.currency, e.order_id, e.entry_path, e.created_at, site.domain AS site_domain,
                       COALESCE(a.title, '已删除文章') AS article_title
                FROM ai_referral_event e
                LEFT JOIN article a ON a.id = e.article_id
                LEFT JOIN ai_attribution_site site
                  ON site.id = e.site_id AND site.tenant_id = e.tenant_id AND site.deleted = 0
                WHERE e.tenant_id = ? AND e.event_type = 'conversion' AND e.created_at >= ?
                ORDER BY e.created_at DESC
                LIMIT 50
                """, tenantId, Timestamp.from(since.toInstant()));
        DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("MM-dd HH:mm");
        List<ConversionEventItem> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String code = String.valueOf(row.get("platform_code"));
            Timestamp ts = (Timestamp) row.get("created_at");
            items.add(new ConversionEventItem(
                    toLong(row.get("id")),
                    code,
                    PLATFORM_NAMES.getOrDefault(code, code),
                    isAiPlatform(code),
                    row.get("article_id") == null ? null : toLong(row.get("article_id")),
                    row.get("article_id") == null && row.get("site_domain") != null
                            ? String.valueOf(row.get("site_domain"))
                            : String.valueOf(row.get("article_title")),
                    row.get("event_name") == null ? "转化" : String.valueOf(row.get("event_name")),
                    toBigDecimal(row.get("event_value")),
                    row.get("currency") == null ? "CNY" : String.valueOf(row.get("currency")),
                    row.get("order_id") == null ? "" : String.valueOf(row.get("order_id")),
                    row.get("entry_path") == null ? "" : String.valueOf(row.get("entry_path")),
                    ts == null ? "" : ts.toLocalDateTime().format(dtFmt)));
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
            String domain = entry.getKey();
            if (host.equals(domain) || host.endsWith("." + domain)) {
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

    private BigDecimal normalizeEventValue(BigDecimal value, String eventType) {
        if (!"conversion".equals(eventType) || value == null || value.signum() < 0) {
            return BigDecimal.ZERO;
        }
        return value.setScale(2, RoundingMode.HALF_UP).min(new BigDecimal("9999999999.99"));
    }

    private String normalizeCurrency(String raw) {
        if (raw == null || raw.isBlank()) return "CNY";
        String value = raw.trim().toUpperCase(Locale.ROOT);
        return value.matches("[A-Z]{3}") ? value : "CNY";
    }

    private String hashIp(String ip) {
        if (ip == null || ip.isBlank()) return null;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(ip.trim().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal decimal) return decimal;
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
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
