package com.lingque.geo.knowledge.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.knowledge.dto.KnowledgeDtos.BrandKnowledgeItemRequest;
import com.lingque.geo.knowledge.dto.KnowledgeDtos.BrandKnowledgeItemResponse;
import com.lingque.geo.knowledge.dto.WebCrawlRequest;
import com.lingque.geo.knowledge.dto.WebCrawlResult;
import com.lingque.geo.knowledge.dto.WebCrawlResult.ExtractedKnowledgeItem;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class WebCrawlService {

    private static final Logger log = LoggerFactory.getLogger(WebCrawlService.class);

    private static final Pattern JSON_ARRAY_PATTERN = Pattern.compile("\\[[\\s\\S]*]");

    private final AiGateway aiGateway;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public WebCrawlService(AiGateway aiGateway, JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.aiGateway = aiGateway;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /**
     * 抓取多个 URL 并通过 AI 提取结构化知识项（预览，不入库）。
     */
    public List<WebCrawlResult> extract(WebCrawlRequest request) {
        Long tenantId = UserContext.getTenantId();
        if (tenantId == null) {
            throw new BizException("请先登录");
        }

        List<String> urls = request.urls();
        if (urls == null || urls.isEmpty()) {
            throw new BizException("请输入至少一个 URL");
        }
        if (urls.size() > 10) {
            throw new BizException("单次最多采集 10 个 URL");
        }

        List<WebCrawlResult> results = new ArrayList<>();
        for (String url : urls) {
            if (!StringUtils.hasText(url)) continue;
            try {
                WebCrawlResult result = crawlAndExtract(url.trim(), tenantId);
                results.add(result);
            } catch (Exception e) {
                log.warn("抓取 URL 失败: {}", url, e);
                results.add(new WebCrawlResult(url.trim(), "抓取失败: " + e.getMessage(), List.of()));
            }
        }
        return results;
    }

    /**
     * 用户确认后批量导入选中的知识项。
     */
    public Map<String, Object> importItems(List<ImportItemRequest> items, String brandProfileId) {
        Long tenantId = UserContext.getTenantId();
        if (tenantId == null) {
            throw new BizException("请先登录");
        }
        if (items == null || items.isEmpty()) {
            throw new BizException("没有可导入的知识项");
        }

        Long bpId = null;
        if (StringUtils.hasText(brandProfileId)) {
            try {
                bpId = Long.parseLong(brandProfileId);
            } catch (NumberFormatException ignored) {
            }
        }

        int imported = 0;
        for (ImportItemRequest item : items) {
            if (!StringUtils.hasText(item.title()) || !StringUtils.hasText(item.content())) {
                continue;
            }
            Long id = com.baomidou.mybatisplus.core.toolkit.IdWorker.getId();
            jdbcTemplate.update("""
                    INSERT INTO brand_knowledge_item (
                        id, tenant_id, brand_profile_id, category, title, content,
                        source_type, source_name, confidence_score, status, sort_order,
                        deleted, created_by, created_at, updated_at
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, NOW(), NOW())
                    """,
                    id,
                    tenantId,
                    bpId,
                    normalize(item.category(), "company"),
                    item.title().trim(),
                    item.content().trim(),
                    "web_crawl",
                    item.sourceName(),
                    item.confidenceScore() != null
                            ? BigDecimal.valueOf(item.confidenceScore())
                            : BigDecimal.valueOf(80),
                    "active",
                    0,
                    UserContext.getUserId()
            );
            imported++;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("importedCount", imported);
        return result;
    }

    // ─────────────── private helpers ───────────────

    private WebCrawlResult crawlAndExtract(String url, Long tenantId) throws Exception {
        // 1. 抓取 HTML
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() >= 400) {
            throw new BizException("HTTP " + response.statusCode());
        }

        String html = response.body();

        // 2. Jsoup 清洗，提取纯文本
        Document doc = Jsoup.parse(html, url);
        String pageTitle = doc.title();
        if (!StringUtils.hasText(pageTitle)) {
            pageTitle = url;
        }

        // 移除 script/style/nav/footer 等无关区域
        doc.select("script, style, nav, footer, header, aside, .sidebar, .menu, .nav, .footer, .header").remove();

        String bodyText = doc.body() != null ? doc.body().text() : doc.text();
        if (!StringUtils.hasText(bodyText)) {
            return new WebCrawlResult(url, pageTitle, List.of());
        }

        // 截断过长文本（LLM token 限制）
        if (bodyText.length() > 8000) {
            bodyText = bodyText.substring(0, 8000);
        }

        // 3. 调用 AI 提取知识
        String systemPrompt = buildSystemPrompt();
        String userPrompt = buildUserPrompt(url, pageTitle, bodyText);

        AiChatResponse aiResponse = aiGateway.invoke(
                tenantId,
                AiScenario.WEB_CRAWL,
                new AiChatRequest(systemPrompt, userPrompt, Map.of("temperature", 0.2))
        );

        if (aiResponse.fallback()) {
            log.warn("AI 降级，无法从 URL 提取知识: {}", url);
            return new WebCrawlResult(url, pageTitle, List.of());
        }

        // 4. 解析 AI 返回的 JSON
        List<ExtractedKnowledgeItem> items = parseAiResponse(aiResponse.answer());
        return new WebCrawlResult(url, pageTitle, items);
    }

    private String buildSystemPrompt() {
        return """
                你是一个品牌知识提取专家。请从以下网页内容中提取品牌相关知识，
                按以下分类输出 JSON 数组：
                - company: 企业介绍（公司名称、历史、规模、使命、愿景等）
                - product: 产品/服务信息（产品名称、功能特点、定价等）
                - advantage: 核心优势/差异化卖点
                - case: 客户案例/成功故事
                - faq: 常见问题与解答
                - term: 行业术语/专有名词解释
                
                每项包含以下字段：
                - category: 分类（上述之一）
                - title: 简短标题（不超过30字）
                - content: 详细内容（50-200字）
                - confidenceScore: 置信度评分（0-100，信息越明确越高）
                
                要求：
                1. 只输出 JSON 数组，不要其他内容
                2. 如果某分类无相关内容则不输出该类
                3. 每个分类最多提取5条
                4. content 必须是有价值的完整信息，不要简单罗列关键词
                """;
    }

    private String buildUserPrompt(String url, String pageTitle, String bodyText) {
        return """
                网页 URL: %s
                网页标题: %s
                
                网页正文内容：
                %s
                
                请从以上内容中提取品牌相关知识，输出 JSON 数组。
                """.formatted(url, pageTitle, bodyText);
    }

    private List<ExtractedKnowledgeItem> parseAiResponse(String answer) {
        if (!StringUtils.hasText(answer)) {
            return List.of();
        }

        try {
            // 尝试直接解析 JSON 数组
            String json = answer.trim();

            // 如果 AI 返回了 markdown 代码块，提取其中的 JSON
            if (json.startsWith("```")) {
                int start = json.indexOf('[');
                int end = json.lastIndexOf(']');
                if (start >= 0 && end > start) {
                    json = json.substring(start, end + 1);
                }
            }

            // 用正则兜底提取 JSON 数组
            if (!json.startsWith("[")) {
                Matcher m = JSON_ARRAY_PATTERN.matcher(answer);
                if (m.find()) {
                    json = m.group();
                } else {
                    return List.of();
                }
            }

            List<Map<String, Object>> rawList = objectMapper.readValue(
                    json, new TypeReference<>() {});

            List<ExtractedKnowledgeItem> items = new ArrayList<>();
            for (Map<String, Object> raw : rawList) {
                String category = getString(raw, "category");
                String title = getString(raw, "title");
                String content = getString(raw, "content");
                int score = getInt(raw, "confidenceScore", 70);

                if (StringUtils.hasText(title) && StringUtils.hasText(content)) {
                    items.add(new ExtractedKnowledgeItem(
                            normalizeCategory(category), title, content, Math.max(0, Math.min(100, score))));
                }
            }
            return items;
        } catch (Exception e) {
            log.warn("解析 AI 返回的 JSON 失败: {}", e.getMessage());
            return List.of();
        }
    }

    private String normalizeCategory(String category) {
        if (category == null) return "company";
        return switch (category.toLowerCase().trim()) {
            case "company", "企业", "公司介绍" -> "company";
            case "product", "产品", "服务" -> "product";
            case "advantage", "优势", "核心优势" -> "advantage";
            case "case", "案例", "客户案例" -> "case";
            case "proof", "资质" -> "proof";
            case "faq", "问答", "常见问题" -> "faq";
            case "term", "术语", "名词" -> "term";
            default -> "company";
        };
    }

    private String normalize(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value.trim() : defaultValue;
    }

    private String getString(Map<String, Object> map, String key) {
        Object v = map.get(key);
        return v != null ? String.valueOf(v) : null;
    }

    private int getInt(Map<String, Object> map, String key, int defaultValue) {
        Object v = map.get(key);
        if (v instanceof Number n) return n.intValue();
        if (v instanceof String s) {
            try { return Integer.parseInt(s); } catch (NumberFormatException e) { return defaultValue; }
        }
        return defaultValue;
    }

    public record ImportItemRequest(
            String category,
            String title,
            String content,
            String sourceName,
            Integer confidenceScore
    ) {}
}
