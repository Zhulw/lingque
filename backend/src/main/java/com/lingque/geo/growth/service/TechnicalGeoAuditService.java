package com.lingque.geo.growth.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.TechnicalAuditCheck;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.TechnicalAuditResponse;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class TechnicalGeoAuditService {

    private static final int MAX_BODY_BYTES = 1_500_000;
    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public TechnicalGeoAuditService(JdbcTemplate jdbcTemplate, TenantGuard tenantGuard, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public TechnicalAuditResponse audit(String rawUrl) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        URI uri = normalizeAndValidate(rawUrl);
        long started = System.nanoTime();
        FetchResult page = fetch(uri, "text/html,application/xhtml+xml", MAX_BODY_BYTES);
        long responseTimeMs = (System.nanoTime() - started) / 1_000_000;

        if (page.status() >= 300 && page.status() < 400) {
            String location = page.location();
            if (location == null || location.isBlank()) {
                throw new BizException("目标页面返回重定向，但没有提供有效地址");
            }
            URI redirected = uri.resolve(location);
            validatePublicAddress(redirected);
            started = System.nanoTime();
            page = fetch(redirected, "text/html,application/xhtml+xml", MAX_BODY_BYTES);
            responseTimeMs += (System.nanoTime() - started) / 1_000_000;
            uri = redirected;
        }

        Document document = Jsoup.parse(page.body(), uri.toString());
        String robotsBody = safeFetchText(originFile(uri, "/robots.txt"), 200_000);
        String llmsBody = safeFetchText(originFile(uri, "/llms.txt"), 300_000);
        List<TechnicalAuditCheck> checks = evaluate(document, page, robotsBody, llmsBody, responseTimeMs);
        int score = checks.stream()
                .filter(check -> "passed".equals(check.status()))
                .mapToInt(TechnicalAuditCheck::weight)
                .sum();
        score += checks.stream()
                .filter(check -> "warning".equals(check.status()))
                .mapToInt(check -> Math.max(1, check.weight() / 2))
                .sum();
        score = Math.min(100, score);

        String level = score >= 85 ? "excellent" : score >= 70 ? "good" : score >= 50 ? "needs_work" : "critical";
        List<String> priorityFixes = checks.stream()
                .filter(check -> !"passed".equals(check.status()))
                .sorted((left, right) -> Integer.compare(right.weight(), left.weight()))
                .limit(5)
                .map(TechnicalAuditCheck::recommendation)
                .toList();

        Long id = IdWorker.getId();
        LocalDateTime auditedAt = LocalDateTime.now();
        jdbcTemplate.update("""
                INSERT INTO geo_technical_audit
                    (id, tenant_id, user_id, url, final_url, score, level, http_status,
                     response_time_ms, checks_json, priority_fixes_json, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, id, tenantId, userId, rawUrl.trim(), uri.toString(), score, level, page.status(),
                responseTimeMs, toJson(checks), toJson(priorityFixes), auditedAt);

        return new TechnicalAuditResponse(id, rawUrl.trim(), uri.toString(), score, level,
                page.status(), responseTimeMs, checks, priorityFixes, auditedAt);
    }

    List<TechnicalAuditCheck> evaluate(
            Document document,
            FetchResult page,
            String robotsBody,
            String llmsBody,
            long responseTimeMs
    ) {
        List<TechnicalAuditCheck> checks = new ArrayList<>();
        String title = document.title().trim();
        String description = contentOf(document.selectFirst("meta[name=description]"));
        String canonical = attrOf(document.selectFirst("link[rel=canonical]"), "href");
        int h1Count = document.select("h1").size();
        String bodyText = document.body() == null ? "" : document.body().text().trim();
        int jsonLdCount = document.select("script[type=application/ld+json]").size();
        int scriptCount = document.select("script[src]").size();
        boolean noIndex = contentOf(document.selectFirst("meta[name=robots]")).toLowerCase(Locale.ROOT).contains("noindex");
        String robots = robotsBody == null ? "" : robotsBody.toLowerCase(Locale.ROOT);
        boolean blocksAll = robots.contains("user-agent: *") && robots.contains("disallow: /");
        boolean blocksAi = List.of("gptbot", "oai-searchbot", "claudebot", "perplexitybot", "google-extended")
                .stream().anyMatch(bot -> robots.contains("user-agent: " + bot) && robots.contains("disallow: /"));
        boolean hasAuthor = document.selectFirst("meta[name=author], [rel=author], [itemprop=author]") != null;
        boolean hasDate = document.selectFirst("time[datetime], meta[property='article:published_time'], meta[property='article:modified_time']") != null;
        boolean hasQuestionStructure = document.select("h2, h3, [itemtype*=FAQPage], [itemtype*=Question]").size() >= 2;

        checks.add(check("http", "页面可访问性", page.status() >= 200 && page.status() < 300 ? "passed" : "failed", 15,
                "HTTP " + page.status() + "，响应 " + responseTimeMs + "ms",
                "确保页面稳定返回 200，并将首字节响应时间控制在 2 秒以内"));
        checks.add(check("metadata", "标题与摘要", title.length() >= 8 && description.length() >= 40 ? "passed" : "warning", 10,
                "标题 " + title.length() + " 字，摘要 " + description.length() + " 字",
                "补充清晰的页面标题和 40–160 字摘要，直接说明页面主题与品牌价值"));
        checks.add(check("heading", "内容层级", h1Count == 1 ? "passed" : "warning", 8,
                "检测到 " + h1Count + " 个 H1",
                "每页保留一个明确 H1，并使用 H2/H3 组织问题、证据和结论"));
        checks.add(check("content", "正文可检索性", bodyText.length() >= 500 ? "passed" : bodyText.length() >= 200 ? "warning" : "failed", 12,
                "可直接读取正文约 " + bodyText.length() + " 字",
                "增加无需交互即可读取的事实、产品、案例和 FAQ 正文"));
        checks.add(check("structured_data", "结构化数据", jsonLdCount > 0 ? "passed" : "warning", 15,
                jsonLdCount > 0 ? "发现 " + jsonLdCount + " 段 JSON-LD" : "未发现 JSON-LD",
                "为组织、产品、文章和 FAQ 添加与页面事实一致的 Schema JSON-LD"));
        checks.add(check("crawlability", "AI 抓取权限", !noIndex && !blocksAll && !blocksAi ? "passed" : "failed", 15,
                noIndex ? "页面包含 noindex" : blocksAi ? "robots.txt 阻止部分 AI Bot" : blocksAll ? "robots.txt 阻止全站抓取" : "未发现明显抓取阻断",
                "移除无意设置的 noindex，并明确允许所需 AI 搜索与检索型 Bot 抓取"));
        checks.add(check("canonical", "规范地址", !canonical.isBlank() ? "passed" : "warning", 7,
                canonical.isBlank() ? "未发现 canonical" : canonical,
                "设置指向当前权威页面的 canonical，避免重复内容分散引用信号"));
        checks.add(check("authority", "作者与时效", hasAuthor && hasDate ? "passed" : "warning", 8,
                "作者=" + hasAuthor + "，日期=" + hasDate,
                "展示真实作者、审核者、发布日期和更新时间，增强内容责任与新鲜度"));
        checks.add(check("ai_readability", "AI 可读结构", hasQuestionStructure && !(bodyText.length() < 300 && scriptCount > 12) ? "passed" : "warning", 7,
                "问题结构=" + hasQuestionStructure + "，外部脚本=" + scriptCount,
                "使用问题式标题、短答案、列表和证据段落，避免核心信息仅通过 JavaScript 渲染"));
        checks.add(check("llms", "AI 说明文件", llmsBody != null && !llmsBody.isBlank() ? "passed" : "warning", 3,
                llmsBody == null || llmsBody.isBlank() ? "未发现 llms.txt" : "已发现 llms.txt",
                "可选：提供简洁的 llms.txt 说明核心栏目；不要用它替代 robots、Schema 和正文优化"));
        return checks;
    }

    private TechnicalAuditCheck check(String key, String label, String status, int weight, String evidence, String recommendation) {
        return new TechnicalAuditCheck(key, label, status, weight, evidence, recommendation);
    }

    private FetchResult fetch(URI uri, String accept, int maxBytes) {
        validatePublicAddress(uri);
        try {
            HttpRequest request = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", accept)
                    .header("User-Agent", "LingqueGeoAudit/1.0 (+https://lingquegeo.com)")
                    .GET()
                    .build();
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            byte[] bytes;
            try (InputStream stream = response.body()) {
                bytes = stream.readNBytes(maxBytes + 1);
            }
            if (bytes.length > maxBytes) {
                throw new BizException("目标页面内容过大，暂不支持审计");
            }
            return new FetchResult(response.statusCode(), new String(bytes, StandardCharsets.UTF_8),
                    response.headers().firstValue("location").orElse(null));
        } catch (BizException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BizException("无法访问目标页面：" + exception.getMessage());
        }
    }

    private String safeFetchText(URI uri, int maxBytes) {
        try {
            FetchResult result = fetch(uri, "text/plain,*/*", maxBytes);
            return result.status() >= 200 && result.status() < 300 ? result.body() : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private URI normalizeAndValidate(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new BizException("URL 不能为空");
        }
        String value = rawUrl.trim();
        if (!value.matches("(?i)^https?://.*")) {
            value = "https://" + value;
        }
        try {
            URI uri = URI.create(value);
            validatePublicAddress(uri);
            return uri;
        } catch (IllegalArgumentException exception) {
            throw new BizException("请输入有效的 HTTP 或 HTTPS 地址");
        }
    }

    private void validatePublicAddress(URI uri) {
        String scheme = uri.getScheme();
        if (!("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) || uri.getHost() == null) {
            throw new BizException("仅支持公开的 HTTP 或 HTTPS 地址");
        }
        try {
            for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
                if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                        || address.isSiteLocalAddress() || address.isMulticastAddress()) {
                    throw new BizException("不允许审计内网或本机地址");
                }
            }
        } catch (BizException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BizException("目标域名无法解析");
        }
    }

    private URI originFile(URI uri, String path) {
        try {
            return new URI(uri.getScheme(), null, uri.getHost(), uri.getPort(), path, null, null);
        } catch (Exception exception) {
            throw new BizException("无法生成审计地址");
        }
    }

    private String contentOf(Element element) {
        return element == null ? "" : element.attr("content").trim();
    }

    private String attrOf(Element element, String name) {
        return element == null ? "" : element.attr(name).trim();
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new BizException("审计结果序列化失败");
        }
    }

    record FetchResult(int status, String body, String location) {
    }
}
