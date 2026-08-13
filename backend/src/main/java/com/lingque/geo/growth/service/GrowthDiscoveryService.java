package com.lingque.geo.growth.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CitationPredictionRequest;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CitationPredictionResponse;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.PredictionCheck;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.PromptTrendItem;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.UrlCitationItem;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.AgentDeliveryStatus;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.AgentDeliveryArticle;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Array;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class GrowthDiscoveryService {

    private static final Pattern LINK_PATTERN = Pattern.compile("https?://|\\[[^]]+]");
    private static final Pattern NUMBER_PATTERN = Pattern.compile("(?:\\d+(?:\\.\\d+)?%|\\d{2,})");
    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;

    public GrowthDiscoveryService(JdbcTemplate jdbcTemplate, TenantGuard tenantGuard) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
    }

    public List<PromptTrendItem> promptTrends(int requestedDays, int requestedLimit) {
        Long tenantId = tenantGuard.requireTenantId();
        int days = Math.max(7, Math.min(requestedDays, 90));
        int limit = Math.max(1, Math.min(requestedLimit, 100));
        Timestamp currentStart = Timestamp.valueOf(LocalDateTime.now().minusDays(days));
        Timestamp previousStart = Timestamp.valueOf(LocalDateTime.now().minusDays(days * 2L));
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT r.question,
                       COUNT(*) FILTER (WHERE r.created_at >= ?) AS current_samples,
                       COUNT(*) FILTER (WHERE r.created_at >= ? AND r.created_at < ?) AS previous_samples,
                       COUNT(*) FILTER (WHERE r.created_at >= ? AND r.brand_mentioned) AS current_mentions,
                       COUNT(*) FILTER (WHERE r.created_at >= ? AND r.created_at < ? AND r.brand_mentioned) AS previous_mentions,
                       COALESCE(AVG(r.visibility_score) FILTER (WHERE r.created_at >= ?), 0) AS avg_visibility,
                       COUNT(DISTINCT r.provider) FILTER (WHERE r.created_at >= ?) AS provider_count
                FROM visibility_response r
                WHERE r.tenant_id = ? AND r.deleted = 0 AND r.status = 'success' AND r.created_at >= ?
                GROUP BY r.question
                HAVING COUNT(*) FILTER (WHERE r.created_at >= ?) > 0
                ORDER BY COUNT(*) FILTER (WHERE r.created_at >= ?) DESC, r.question
                LIMIT ?
                """, currentStart, previousStart, currentStart, currentStart, previousStart, currentStart,
                currentStart, currentStart, tenantId, previousStart, currentStart, currentStart, limit);
        return rows.stream().map(row -> {
            long current = number(row.get("current_samples"));
            long previous = number(row.get("previous_samples"));
            BigDecimal currentMention = percent(number(row.get("current_mentions")), current);
            BigDecimal previousMention = percent(number(row.get("previous_mentions")), previous);
            BigDecimal sampleGrowth = growth(current, previous);
            BigDecimal mentionChange = currentMention.subtract(previousMention).setScale(2, RoundingMode.HALF_UP);
            BigDecimal visibility = decimal(row.get("avg_visibility"));
            BigDecimal opportunity = new BigDecimal("100").subtract(currentMention)
                    .multiply(new BigDecimal("0.55"))
                    .add(new BigDecimal("100").subtract(visibility.min(new BigDecimal("100"))).multiply(new BigDecimal("0.25")))
                    .add(sampleGrowth.max(BigDecimal.ZERO).min(new BigDecimal("100")).multiply(new BigDecimal("0.20")))
                    .setScale(2, RoundingMode.HALF_UP);
            String trend = sampleGrowth.compareTo(new BigDecimal("20")) >= 0 ? "rising"
                    : sampleGrowth.compareTo(new BigDecimal("-20")) <= 0 ? "declining" : "stable";
            String question = text(row.get("question"));
            return new PromptTrendItem(question, intent(question), current, previous, sampleGrowth,
                    currentMention, previousMention, mentionChange, visibility, (int) number(row.get("provider_count")),
                    opportunity, trend, recommendation(trend, currentMention));
        }).sorted((a, b) -> b.opportunityScore().compareTo(a.opportunityScore())).toList();
    }

    public List<UrlCitationItem> urlCitations(int requestedDays, int requestedLimit) {
        Long tenantId = tenantGuard.requireTenantId();
        int days = Math.max(7, Math.min(requestedDays, 365));
        int limit = Math.max(1, Math.min(requestedLimit, 200));
        Timestamp currentStart = Timestamp.valueOf(LocalDateTime.now().minusDays(days));
        Timestamp previousStart = Timestamp.valueOf(LocalDateTime.now().minusDays(days * 2L));
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                WITH citations AS (
                    SELECT COALESCE(NULLIF(s.normalized_url, ''), s.source_url) AS url,
                           MAX(s.domain) AS domain, BOOL_OR(s.is_owned) AS owned,
                           COUNT(*) FILTER (WHERE s.created_at >= ?) AS current_citations,
                           COUNT(*) FILTER (WHERE s.created_at >= ? AND s.created_at < ?) AS previous_citations,
                           COUNT(DISTINCT s.response_id) FILTER (WHERE s.created_at >= ?) AS answer_count,
                           COUNT(DISTINCT r.provider) FILTER (WHERE s.created_at >= ?) AS provider_count,
                           ARRAY_AGG(DISTINCT r.question) FILTER (WHERE s.created_at >= ?) AS questions,
                           ARRAY_AGG(DISTINCT r.provider) FILTER (WHERE s.created_at >= ?) AS providers
                    FROM visibility_source s
                    LEFT JOIN visibility_response r ON r.id = s.response_id AND r.deleted = 0
                    WHERE s.tenant_id = ? AND s.deleted = 0 AND s.created_at >= ?
                      AND COALESCE(NULLIF(s.normalized_url, ''), s.source_url) IS NOT NULL
                    GROUP BY COALESCE(NULLIF(s.normalized_url, ''), s.source_url)
                )
                SELECT c.*,
                       (SELECT COUNT(*) FROM bot_traffic_event b WHERE b.tenant_id = ? AND b.created_at >= ?
                         AND (b.page_url = c.url OR (b.path IS NOT NULL AND length(b.path) > 1 AND c.url LIKE '%' || b.path || '%'))) AS bot_visits,
                       (SELECT COUNT(DISTINCT e.session_id) FROM ai_referral_event e WHERE e.tenant_id = ? AND e.created_at >= ?
                         AND e.is_ai = TRUE AND e.entry_path IS NOT NULL AND length(e.entry_path) > 1 AND c.url LIKE '%' || e.entry_path || '%') AS ai_sessions,
                       (SELECT COUNT(*) FROM ai_referral_event e WHERE e.tenant_id = ? AND e.created_at >= ?
                         AND e.is_ai = TRUE AND e.event_type = 'conversion' AND e.entry_path IS NOT NULL
                         AND length(e.entry_path) > 1 AND c.url LIKE '%' || e.entry_path || '%') AS conversions,
                       (SELECT COALESCE(SUM(e.event_value), 0) FROM ai_referral_event e WHERE e.tenant_id = ? AND e.created_at >= ?
                         AND e.is_ai = TRUE AND e.event_type = 'conversion' AND e.entry_path IS NOT NULL
                         AND length(e.entry_path) > 1 AND c.url LIKE '%' || e.entry_path || '%') AS revenue
                FROM citations c
                ORDER BY c.current_citations DESC, c.previous_citations DESC LIMIT ?
                """, currentStart, previousStart, currentStart, currentStart, currentStart, currentStart, currentStart,
                tenantId, previousStart, tenantId, currentStart, tenantId, currentStart,
                tenantId, currentStart, tenantId, currentStart, limit);
        return rows.stream().map(row -> {
            long current = number(row.get("current_citations"));
            long previous = number(row.get("previous_citations"));
            long delta = current - previous;
            boolean owned = Boolean.TRUE.equals(row.get("owned"));
            String status = current == 0 && previous > 0 ? "lost" : delta > 0 ? "growing" : delta < 0 ? "declining" : "stable";
            return new UrlCitationItem(text(row.get("url")), text(row.get("domain")), owned, current, previous,
                    delta, growth(current, previous), (int) number(row.get("answer_count")),
                    (int) number(row.get("provider_count")), number(row.get("bot_visits")), number(row.get("ai_sessions")),
                    number(row.get("conversions")), decimal(row.get("revenue")), array(row.get("questions")),
                    array(row.get("providers")), status,
                    urlRecommendation(status, owned, number(row.get("ai_sessions")), number(row.get("conversions"))));
        }).toList();
    }

    public CitationPredictionResponse predict(CitationPredictionRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        String title = clean(request.title());
        String summary = clean(request.summary());
        String content = clean(request.content());
        boolean hasSchema = Boolean.TRUE.equals(request.hasSchema());
        List<String> keywords = request.keywords() == null ? List.of() : request.keywords();
        if (request.articleId() != null && (!StringUtils.hasText(title) || !StringUtils.hasText(content))) {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                    SELECT title, summary, content, schema_json_ld, keywords FROM article
                    WHERE id = ? AND tenant_id = ? AND deleted = 0
                    """, request.articleId(), tenantId);
            if (rows.isEmpty()) throw new BizException("文章不存在或无权访问");
            Map<String, Object> article = rows.getFirst();
            if (!StringUtils.hasText(title)) title = text(article.get("title"));
            if (!StringUtils.hasText(summary)) summary = text(article.get("summary"));
            if (!StringUtils.hasText(content)) content = text(article.get("content"));
            if (!hasSchema) hasSchema = StringUtils.hasText(text(article.get("schema_json_ld")));
            if (keywords.isEmpty()) keywords = array(article.get("keywords"));
        }
        if (!StringUtils.hasText(title) || !StringUtils.hasText(content)) throw new BizException("标题和正文不能为空");

        List<PredictionCheck> checks = new ArrayList<>();
        add(checks, "answer", "标题与摘要直接回答问题", title.length() >= 8 && title.length() <= 80 && summary.length() >= 50, 14,
                "标题 " + title.length() + " 字，摘要 " + summary.length() + " 字", "补充 50–200 字的结论型摘要，并让标题对应一个明确问题");
        add(checks, "depth", "内容深度", content.length() >= 1200, 15, "正文约 " + content.length() + " 字",
                "扩充到至少 1200 字，覆盖定义、步骤、案例、边界条件和结论");
        long headings = content.lines().filter(line -> line.trim().matches("#{1,4}\\s+.+")).count();
        add(checks, "structure", "语义结构", headings >= 4, 12, "识别到 " + headings + " 个 Markdown 标题",
                "使用不少于 4 个层级清晰的小标题拆分主题");
        String lower = content.toLowerCase(Locale.ROOT);
        boolean faq = lower.contains("faq") || lower.contains("常见问题") || lower.matches("(?s).*#{1,4}\\s*问.*");
        add(checks, "faq", "FAQ 与问答结构", faq, 10, faq ? "已识别 FAQ/问答结构" : "未识别 FAQ",
                "加入 3–5 个用户真实问题，并给出简洁直接的答案");
        boolean evidence = LINK_PATTERN.matcher(content).find() && NUMBER_PATTERN.matcher(content).find();
        add(checks, "evidence", "可核验证据", evidence, 16, evidence ? "同时包含数据和引用链接" : "数据或引用链接不足",
                "为关键结论补充日期、数据、案例和可访问的权威来源链接");
        add(checks, "schema", "结构化数据", hasSchema, 12, hasSchema ? "已绑定 Schema" : "未绑定 Schema",
                "发布前生成 Article、FAQPage、HowTo 或 Product JSON-LD");
        long paragraphs = Arrays.stream(content.split("\\n\\s*\\n")).filter(p -> p.trim().length() > 20).count();
        add(checks, "readability", "段落可检索性", paragraphs >= 6, 9, "有效段落 " + paragraphs + " 个",
                "把长段落拆成独立事实块，每段表达一个清晰结论");
        boolean comparison = containsAny(lower, "对比", "区别", "适合", "案例", "优缺点", "步骤");
        add(checks, "decision", "决策信息", comparison, 7, comparison ? "包含对比、案例或步骤" : "缺少决策型信息",
                "增加对比表、适用场景、案例或操作步骤");
        add(checks, "keywords", "主题实体覆盖", keywords.size() >= 3, 5, "配置关键词 " + keywords.size() + " 个",
                "配置至少 3 个品牌、产品和行业实体关键词");
        int score = checks.stream().mapToInt(PredictionCheck::score).sum();
        BigDecimal probability = BigDecimal.valueOf(Math.min(95, 5 + score * 0.9)).setScale(1, RoundingMode.HALF_UP);
        String level = score >= 82 ? "high" : score >= 62 ? "medium" : "low";
        List<String> recommendations = checks.stream().filter(item -> !item.passed()).map(PredictionCheck::recommendation).limit(5).toList();
        List<String> matchedPrompts = matchPrompts(tenantId, title + " " + summary + " " + String.join(" ", keywords));
        return new CitationPredictionResponse(score, probability, level,
                "基于结构、证据、Schema、可读性与主题覆盖的发布前启发式预测，不代表任何 AI 平台的排名承诺",
                checks, recommendations, matchedPrompts);
    }

    public AgentDeliveryStatus agentDeliveryStatus() {
        Long tenantId = tenantGuard.requireTenantId();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT id, title, updated_at FROM article
                WHERE tenant_id = ? AND deleted = 0 AND publish_status = 'published'
                ORDER BY updated_at DESC LIMIT 20
                """, tenantId);
        List<AgentDeliveryArticle> articles = rows.stream().map(row -> {
            Long id = number(row.get("id"));
            return new AgentDeliveryArticle(id, text(row.get("title")), "/article/" + id,
                    "/api/v1/public/agent/articles/" + id,
                    "/api/v1/public/agent/articles/" + id + "?format=markdown",
                    row.get("updated_at") instanceof Timestamp timestamp ? timestamp.toLocalDateTime() : null);
        }).toList();
        long total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM article WHERE tenant_id = ? AND deleted = 0 AND publish_status = 'published'
                """, Long.class, tenantId);
        return new AgentDeliveryStatus(tenantId, total,
                "/api/v1/public/agent/llms.txt?tenantId=" + tenantId,
                "/api/v1/public/agent/manifest/" + tenantId, articles);
    }

    private List<String> matchPrompts(Long tenantId, String text) {
        List<String> terms = Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
                .filter(item -> item.length() >= 2).distinct().limit(30).toList();
        if (terms.isEmpty()) return List.of();
        List<String> questions = jdbcTemplate.queryForList("""
                SELECT DISTINCT question FROM visibility_response WHERE tenant_id = ? AND deleted = 0
                ORDER BY question LIMIT 300
                """, String.class, tenantId);
        return questions.stream().filter(question -> terms.stream().anyMatch(term -> question.toLowerCase(Locale.ROOT).contains(term))).limit(8).toList();
    }

    private void add(List<PredictionCheck> checks, String key, String label, boolean passed, int max,
                     String evidence, String recommendation) {
        checks.add(new PredictionCheck(key, label, passed, passed ? max : 0, max, evidence, recommendation));
    }
    private BigDecimal percent(long value, long total) { return total == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(value * 100.0 / total).setScale(2, RoundingMode.HALF_UP); }
    private BigDecimal growth(long current, long previous) { return previous == 0 ? (current == 0 ? BigDecimal.ZERO : new BigDecimal("100")) : BigDecimal.valueOf((current - previous) * 100.0 / previous).setScale(2, RoundingMode.HALF_UP); }
    private long number(Object value) { return value instanceof Number n ? n.longValue() : 0; }
    private BigDecimal decimal(Object value) { return value == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(value)).setScale(2, RoundingMode.HALF_UP); }
    private String text(Object value) { return value == null ? "" : String.valueOf(value); }
    private String clean(String value) { return value == null ? "" : value.trim(); }
    private List<String> array(Object value) {
        if (value == null) return List.of();
        try {
            Object raw = value instanceof Array sqlArray ? sqlArray.getArray() : value;
            if (raw instanceof Object[] values) return Arrays.stream(values).filter(v -> v != null).map(String::valueOf).limit(12).toList();
        } catch (Exception ignored) { }
        return List.of();
    }
    private String intent(String question) {
        String value = question.toLowerCase(Locale.ROOT);
        if (containsAny(value, "推荐", "哪家", "best")) return "recommendation";
        if (containsAny(value, "对比", "区别", "vs")) return "comparison";
        if (containsAny(value, "价格", "费用", "多少钱")) return "purchase";
        if (containsAny(value, "如何", "怎么", "教程")) return "solution";
        return "awareness";
    }
    private boolean containsAny(String value, String... needles) { for (String needle : needles) if (value.contains(needle)) return true; return false; }
    private String recommendation(String trend, BigDecimal mentionRate) {
        if ("rising".equals(trend) && mentionRate.compareTo(new BigDecimal("50")) < 0) return "趋势上升但品牌缺席，优先创建对位内容并加入监测";
        if (mentionRate.compareTo(new BigDecimal("50")) < 0) return "品牌提及偏低，补充直接答案、证据和差异化案例";
        return "已有品牌优势，持续更新事实并扩大引用来源";
    }
    private String urlRecommendation(String status, boolean owned, long sessions, long conversions) {
        if ("lost".equals(status)) return "引用已丢失，检查页面可访问性、内容更新和原引用事实";
        if (!owned) return "研究该外部来源的证据结构，并规划 PR、合作或自有内容补位";
        if (sessions > 0 && conversions == 0) return "已有 AI 流量但未转化，优化 CTA、表单和落地页价值主张";
        if ("declining".equals(status)) return "引用正在下降，更新数据、FAQ、Schema 和页面时间信号";
        return "保持内容更新，并围绕关联 Prompt 扩展事实与案例";
    }
}
