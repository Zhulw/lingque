package com.lingque.geo.bottraffic.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.bottraffic.dto.BotTrafficDtos.BeaconRequest;
import com.lingque.geo.bottraffic.dto.BotTrafficDtos.BotInfo;
import com.lingque.geo.bottraffic.dto.BotTrafficDtos.BotItem;
import com.lingque.geo.bottraffic.dto.BotTrafficDtos.CategoryItem;
import com.lingque.geo.bottraffic.dto.BotTrafficDtos.OverviewResponse;
import com.lingque.geo.bottraffic.dto.BotTrafficDtos.PageItem;
import com.lingque.geo.bottraffic.dto.BotTrafficDtos.PageStatItem;
import com.lingque.geo.bottraffic.dto.BotTrafficDtos.PageUpsertRequest;
import com.lingque.geo.bottraffic.dto.BotTrafficDtos.Totals;
import com.lingque.geo.bottraffic.dto.BotTrafficDtos.TrendPoint;
import com.lingque.geo.bottraffic.entity.SitePageEntity;
import com.lingque.geo.bottraffic.mapper.SitePageMapper;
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

/** Bot/CDN 流量识别与转化归因：UA 指纹识别 + 公开埋点采集 + 租户侧总览 */
@Service
public class BotTrafficService {

    private static final Logger log = LoggerFactory.getLogger(BotTrafficService.class);
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final JdbcTemplate jdbcTemplate;
    private final SitePageMapper sitePageMapper;
    private final TenantGuard tenantGuard;

    public BotTrafficService(JdbcTemplate jdbcTemplate,
                             SitePageMapper sitePageMapper,
                             TenantGuard tenantGuard) {
        this.jdbcTemplate = jdbcTemplate;
        this.sitePageMapper = sitePageMapper;
        this.tenantGuard = tenantGuard;
    }

    // ─── 公开埋点（CDN 日志 / 站点 JS 上报） ──────────────────

    @Transactional
    public void track(BeaconRequest request, String userAgent, String ip) {
        if (request == null || request.url() == null || request.url().isBlank()) return;
        if (userAgent == null || userAgent.isBlank()) return;

        BotInfo bot = detectBot(userAgent);
        if (bot == null) {
            // 非 Bot 流量不记录：本功能只关注 AI Bot 访问与转化归因
            return;
        }

        Long tenantId = resolveTenant(request.url());
        if (tenantId == null) return;

        String pageUrl = trim(request.url(), 1000);
        String eventType = "conversion".equals(request.eventType()) ? "conversion" : "pageview";

        // 尝试归属到登记的站点页面
        Long pageId = null;
        boolean pageIsConversion = false;
        String host = hostOf(pageUrl);
        List<SitePageEntity> pages = sitePageMapper.selectList(new LambdaQueryWrapper<SitePageEntity>()
                .eq(SitePageEntity::getTenantId, tenantId)
                .eq(SitePageEntity::getDeleted, 0));
        for (SitePageEntity page : pages) {
            if (matches(page.getUrl(), pageUrl, host)) {
                pageId = page.getId();
                pageIsConversion = Boolean.TRUE.equals(page.getIsConversion());
                break;
            }
        }
        // 目标页标记为转化页时，视为一次转化事件
        if (pageIsConversion) {
            eventType = "conversion";
        }

        jdbcTemplate.update("""
                        INSERT INTO bot_traffic_event
                            (id, tenant_id, page_id, page_url, bot_name, bot_category, bot_label,
                             event_type, path, referer, user_agent, ip, status_code, created_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                com.baomidou.mybatisplus.core.toolkit.IdWorker.getId(),
                tenantId,
                pageId,
                pageUrl,
                bot.name(),
                bot.category(),
                bot.label(),
                eventType,
                trim(request.path(), 500),
                trim(request.referer(), 500),
                trim(userAgent, 500),
                trim(ip, 64),
                request.statusCode(),
                OffsetDateTime.now());
    }

    // ─── 站点页面管理（登录后，租户隔离） ─────────────────────

    public List<PageItem> listPages() {
        Long tenantId = tenantGuard.requireTenantId();
        List<SitePageEntity> pages = sitePageMapper.selectList(new LambdaQueryWrapper<SitePageEntity>()
                .eq(SitePageEntity::getTenantId, tenantId)
                .eq(SitePageEntity::getDeleted, 0)
                .orderByDesc(SitePageEntity::getCreatedAt));

        List<PageItem> items = new ArrayList<>();
        for (SitePageEntity page : pages) {
            Map<String, Object> stat = jdbcTemplate.queryForMap("""
                    SELECT COUNT(*) FILTER (WHERE event_type = 'pageview') AS visits,
                           COUNT(*) FILTER (WHERE event_type = 'conversion') AS conversions
                    FROM bot_traffic_event
                    WHERE tenant_id = ? AND page_id = ?
                    """, tenantId, page.getId());
            items.add(new PageItem(
                    page.getId(),
                    page.getTitle(),
                    page.getUrl(),
                    page.getUrlPath(),
                    page.getIsConversion(),
                    page.getIsActive(),
                    toLong(stat.get("visits")),
                    toLong(stat.get("conversions")),
                    page.getCreatedAt()));
        }
        return items;
    }

    public PageItem createPage(PageUpsertRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        SitePageEntity page = new SitePageEntity();
        page.setTenantId(tenantId);
        page.setTitle(trim(request.title(), 200));
        page.setUrl(trim(request.url(), 1000));
        page.setUrlPath(pathOf(request.url()));
        page.setIsConversion(Boolean.TRUE.equals(request.isConversion()));
        page.setIsActive(request.isActive() == null || request.isActive());
        page.setCreatedAt(OffsetDateTime.now());
        page.setUpdatedAt(OffsetDateTime.now());
        page.setDeleted(0);
        sitePageMapper.insert(page);
        return toPageItem(page);
    }

    public PageItem updatePage(Long id, PageUpsertRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        SitePageEntity page = sitePageMapper.selectOne(new LambdaQueryWrapper<SitePageEntity>()
                .eq(SitePageEntity::getId, id)
                .eq(SitePageEntity::getTenantId, tenantId)
                .eq(SitePageEntity::getDeleted, 0));
        if (page == null) {
            throw new IllegalArgumentException("站点页面不存在");
        }
        if (request.title() != null) page.setTitle(trim(request.title(), 200));
        if (request.url() != null && !request.url().isBlank()) {
            page.setUrl(trim(request.url(), 1000));
            page.setUrlPath(pathOf(request.url()));
        }
        if (request.isConversion() != null) page.setIsConversion(request.isConversion());
        if (request.isActive() != null) page.setIsActive(request.isActive());
        page.setUpdatedAt(OffsetDateTime.now());
        sitePageMapper.updateById(page);
        return toPageItem(page);
    }

    public void deletePage(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        SitePageEntity page = sitePageMapper.selectOne(new LambdaQueryWrapper<SitePageEntity>()
                .eq(SitePageEntity::getId, id)
                .eq(SitePageEntity::getTenantId, tenantId)
                .eq(SitePageEntity::getDeleted, 0));
        if (page == null) {
            throw new IllegalArgumentException("站点页面不存在");
        }
        sitePageMapper.deleteById(id);
    }

    // ─── 总览（登录后，租户隔离） ─────────────────────────────

    public OverviewResponse getOverview(int days) {
        Long tenantId = tenantGuard.requireTenantId();
        int safeDays = Math.max(1, Math.min(days, 90));
        OffsetDateTime since = LocalDate.now().atStartOfDay(ZoneId.systemDefault())
                .minusDays(safeDays - 1L).toOffsetDateTime();
        Timestamp sinceTs = Timestamp.from(since.toInstant());

        Totals totals = queryTotals(tenantId, sinceTs);
        List<BotItem> bots = queryBots(tenantId, sinceTs);
        List<CategoryItem> categories = queryCategories(tenantId, sinceTs);
        List<TrendPoint> trend = queryTrend(tenantId, sinceTs, safeDays);
        List<PageStatItem> pages = queryPages(tenantId, sinceTs);
        return new OverviewResponse(totals, bots, trend, pages, categories);
    }

    private Totals queryTotals(Long tenantId, Timestamp since) {
        Map<String, Object> row = jdbcTemplate.queryForMap("""
                SELECT
                    COUNT(*)                                        AS visits,
                    COUNT(*) FILTER (WHERE bot_category IN ('chatgpt','claude','perplexity','gemini','doubao','qwen','kimi','baidu','hunyuan','meta','grok','cohere','you')) AS ai_visits,
                    COUNT(*) FILTER (WHERE event_type = 'conversion') AS conversions
                FROM bot_traffic_event
                WHERE tenant_id = ? AND created_at >= ?
                """, tenantId, since);
        long visits = toLong(row.get("visits"));
        long conversions = toLong(row.get("conversions"));
        return new Totals(visits, toLong(row.get("ai_visits")), conversions,
                percent(conversions, visits));
    }

    private List<BotItem> queryBots(Long tenantId, Timestamp since) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT
                    bot_name, bot_label, bot_category,
                    COUNT(*)                                       AS visits,
                    COUNT(*) FILTER (WHERE event_type = 'conversion') AS conversions
                FROM bot_traffic_event
                WHERE tenant_id = ? AND created_at >= ?
                GROUP BY bot_name, bot_label, bot_category
                ORDER BY visits DESC
                """, tenantId, since);
        long total = rows.stream().mapToLong(r -> toLong(r.get("visits"))).sum();
        List<BotItem> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String name = String.valueOf(row.get("bot_name"));
            String category = String.valueOf(row.get("bot_category"));
            long visits = toLong(row.get("visits"));
            long conversions = toLong(row.get("conversions"));
            items.add(new BotItem(
                    name,
                    String.valueOf(row.get("bot_label")),
                    category,
                    isAiCategory(category),
                    visits,
                    conversions,
                    percent(conversions, visits),
                    total > 0 ? BigDecimal.valueOf(visits).multiply(BigDecimal.valueOf(100))
                            .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO));
        }
        return items;
    }

    private List<CategoryItem> queryCategories(Long tenantId, Timestamp since) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT bot_category, COUNT(*) AS visits
                FROM bot_traffic_event
                WHERE tenant_id = ? AND created_at >= ?
                GROUP BY bot_category
                ORDER BY visits DESC
                """, tenantId, since);
        List<CategoryItem> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String category = String.valueOf(row.get("bot_category"));
            items.add(new CategoryItem(category, CATEGORY_LABELS.getOrDefault(category, category),
                    toLong(row.get("visits"))));
        }
        return items;
    }

    private List<TrendPoint> queryTrend(Long tenantId, Timestamp since, int days) {
        Map<String, long[]> byDay = new HashMap<>();
        jdbcTemplate.query("""
                SELECT to_char(created_at, 'YYYY-MM-DD') AS d,
                       COUNT(*) FILTER (WHERE event_type = 'pageview')   AS visits,
                       COUNT(*) FILTER (WHERE event_type = 'conversion') AS conversions
                FROM bot_traffic_event
                WHERE tenant_id = ? AND created_at >= ?
                GROUP BY d
                """, rs -> {
            byDay.put(rs.getString("d"), new long[]{rs.getLong("visits"), rs.getLong("conversions")});
        }, tenantId, since);

        List<TrendPoint> trend = new ArrayList<>(days);
        for (int i = 0; i < days; i++) {
            String day = LocalDate.now().minusDays(days - 1L - i).format(DAY_FMT);
            long[] values = byDay.getOrDefault(day, new long[]{0L, 0L});
            trend.add(new TrendPoint(day, values[0], values[1]));
        }
        return trend;
    }

    private List<PageStatItem> queryPages(Long tenantId, Timestamp since) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT
                    page_id,
                    COUNT(*)                                       AS visits,
                    COUNT(*) FILTER (WHERE event_type = 'conversion') AS conversions
                FROM bot_traffic_event
                WHERE tenant_id = ? AND page_id IS NOT NULL AND created_at >= ?
                GROUP BY page_id
                ORDER BY visits DESC
                LIMIT 10
                """, tenantId, since);
        List<PageStatItem> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            long pageId = toLong(row.get("page_id"));
            String url = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(url, '') FROM site_page WHERE id = ? AND deleted = 0",
                    String.class, pageId);
            String title = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(title, '') FROM site_page WHERE id = ? AND deleted = 0",
                    String.class, pageId);
            items.add(new PageStatItem(
                    pageId,
                    title == null || title.isBlank() ? "未命名页面" : title,
                    url == null ? "" : url,
                    toLong(row.get("visits")),
                    toLong(row.get("conversions"))));
        }
        return items;
    }

    // ─── UA 指纹识别 ──────────────────────────────────────────

    /** 识别 User-Agent 是否为已知 Bot；非 Bot 返回 null */
    public BotInfo detectBot(String userAgent) {
        if (userAgent == null) return null;
        String ua = userAgent.toLowerCase(Locale.ROOT);

        for (BotRule rule : BOT_RULES) {
            if (ua.contains(rule.pattern())) {
                return new BotInfo(rule.name(), rule.category(), rule.label());
            }
        }
        return null;
    }

    /** Bot 指纹规则：pattern 为小写 UA 包含匹配，顺序即优先级 */
    private record BotRule(String pattern, String name, String category, String label) {
    }

    private static final List<BotRule> BOT_RULES = List.of(
            new BotRule("gptbot", "GPTBot", "chatgpt", "ChatGPT"),
            new BotRule("chatgpt-user", "ChatGPT-User", "chatgpt", "ChatGPT"),
            new BotRule("oai-searchbot", "OAI-SearchBot", "chatgpt", "ChatGPT"),
            new BotRule("claudebot", "ClaudeBot", "claude", "Claude"),
            new BotRule("claude-web", "Claude-Web", "claude", "Claude"),
            new BotRule("anthropic-ai", "Anthropic-AI", "claude", "Claude"),
            new BotRule("perplexitybot", "PerplexityBot", "perplexity", "Perplexity"),
            new BotRule("google-extended", "Google-Extended", "gemini", "Google AI"),
            new BotRule("googleother", "GoogleOther", "gemini", "Google AI"),
            new BotRule("goog-vertex-ai", "Vertex-AI", "gemini", "Google AI"),
            new BotRule("bytespider", "Bytespider", "doubao", "豆包"),
            new BotRule("bytedance", "ByteDance", "doubao", "豆包"),
            new BotRule("amazonbot", "Amazonbot", "amazon", "Amazon"),
            new BotRule("meta-externalagent", "Meta-ExternalAgent", "meta", "Meta AI"),
            new BotRule("cohere-ai", "Cohere-AI", "cohere", "Cohere"),
            new BotRule("youbot", "YouBot", "you", "You.com"),
            new BotRule("timpibot", "TimpiBot", "you", "You.com"),
            new BotRule("iaskspider", "iAsk", "you", "iAsk"),
            new BotRule("bingbot", "Bingbot", "copilot", "Bing/Copilot"),
            new BotRule("baiduspider", "Baiduspider", "baidu", "百度"),
            new BotRule("applebot", "Applebot", "apple", "Apple"),
            new BotRule("sogou", "Sogou", "baidu", "搜狗"),
            new BotRule("facebookexternalhit", "facebook", "other", "Facebook"),
            new BotRule("slackbot", "Slackbot", "other", "Slack"),
            new BotRule("linkedinbot", "LinkedInBot", "other", "LinkedIn"),
            new BotRule("ahrefsbot", "AhrefsBot", "seo", "SEO 爬虫"),
            new BotRule("semrushbot", "SemrushBot", "seo", "SEO 爬虫"),
            new BotRule("mj12bot", "MJ12bot", "seo", "SEO 爬虫"),
            new BotRule("dotbot", "DotBot", "seo", "SEO 爬虫"),
            new BotRule("barkrowler", "Barkrowler", "seo", "SEO 爬虫"),
            new BotRule("petalbot", "PetalBot", "seo", "SEO 爬虫")
    );

    private static final Map<String, String> CATEGORY_LABELS = Map.ofEntries(
            Map.entry("chatgpt", "ChatGPT"),
            Map.entry("claude", "Claude"),
            Map.entry("perplexity", "Perplexity"),
            Map.entry("gemini", "Google AI"),
            Map.entry("doubao", "豆包/字节"),
            Map.entry("qwen", "通义千问"),
            Map.entry("kimi", "Kimi"),
            Map.entry("baidu", "百度"),
            Map.entry("hunyuan", "腾讯混元"),
            Map.entry("meta", "Meta AI"),
            Map.entry("grok", "Grok"),
            Map.entry("cohere", "Cohere"),
            Map.entry("you", "You.com"),
            Map.entry("amazon", "Amazon"),
            Map.entry("apple", "Apple"),
            Map.entry("seo", "SEO 爬虫"),
            Map.entry("other", "其他 Bot")
    );

    private boolean isAiCategory(String category) {
        if (category == null) return false;
        return switch (category) {
            case "chatgpt", "claude", "perplexity", "gemini", "doubao", "qwen", "kimi",
                 "baidu", "hunyuan", "meta", "grok", "cohere", "you", "amazon" -> true;
            default -> false;
        };
    }

    // ─── 辅助 ─────────────────────────────────────────────────

    /** 通过页面 URL 匹配登记的站点页面归属租户 */
    private Long resolveTenant(String pageUrl) {
        String host = hostOf(pageUrl);
        if (host.isBlank()) return null;
        try {
            List<SitePageEntity> pages = sitePageMapper.selectList(new LambdaQueryWrapper<SitePageEntity>()
                    .eq(SitePageEntity::getDeleted, 0)
                    .eq(SitePageEntity::getIsActive, true)
                    .last("LIMIT 100"));
            for (SitePageEntity page : pages) {
                if (matches(page.getUrl(), pageUrl, host)) {
                    return page.getTenantId();
                }
            }
        } catch (Exception e) {
            log.warn("解析 Bot 流量租户失败 url={}", pageUrl, e);
        }
        return null;
    }

    private boolean matches(String registeredUrl, String pageUrl, String pageHost) {
        if (registeredUrl == null || registeredUrl.isBlank()) return false;
        String registered = registeredUrl.toLowerCase(Locale.ROOT);
        String target = pageUrl.toLowerCase(Locale.ROOT);
        if (registered.equals(target)) return true;
        String registeredHost = hostOf(registeredUrl);
        if (registeredHost.isBlank()) return false;
        if (!registeredHost.equals(pageHost)) return false;
        // 同域名：登记的是域名或路径前缀时按前缀匹配
        return registered.equals(registeredHost) || target.startsWith(registered)
                || registered.startsWith(target);
    }

    private String hostOf(String url) {
        if (url == null || url.isBlank()) return "";
        try {
            URI uri = URI.create(url.trim());
            String host = uri.getHost();
            return host == null ? "" : host.toLowerCase(Locale.ROOT).replaceFirst("^www\\.", "");
        } catch (Exception e) {
            return "";
        }
    }

    private String pathOf(String url) {
        if (url == null || url.isBlank()) return "";
        try {
            URI uri = URI.create(url.trim());
            String path = uri.getPath();
            return path == null ? "" : trim(path, 500);
        } catch (Exception e) {
            return "";
        }
    }

    private PageItem toPageItem(SitePageEntity page) {
        return new PageItem(page.getId(), page.getTitle(), page.getUrl(), page.getUrlPath(),
                page.getIsConversion(), page.getIsActive(), 0L, 0L, page.getCreatedAt());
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
