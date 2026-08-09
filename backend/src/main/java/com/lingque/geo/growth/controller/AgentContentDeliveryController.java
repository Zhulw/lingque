package com.lingque.geo.growth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.common.exception.BizException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 将已公开发布的同一份文章内容转换为轻量 HTML、Markdown 或 JSON。
 * 不改变事实、不隐藏内容，仅移除视觉层冗余并增加机器可读结构。
 */
@RestController
@RequestMapping("/public/agent")
public class AgentContentDeliveryController {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public AgentContentDeliveryController(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/articles/{id}")
    public ResponseEntity<String> article(@PathVariable Long id,
                                          @RequestParam(defaultValue = "html") String format) throws Exception {
        Map<String, Object> article = loadPublished(id);
        String normalized = format == null ? "html" : format.trim().toLowerCase();
        String body;
        MediaType contentType;
        if ("markdown".equals(normalized) || "md".equals(normalized)) {
            body = markdownDocument(article);
            contentType = MediaType.parseMediaType("text/markdown;charset=UTF-8");
        } else if ("json".equals(normalized)) {
            body = objectMapper.writeValueAsString(agentDocument(article));
            contentType = MediaType.APPLICATION_JSON;
        } else {
            body = htmlDocument(article);
            contentType = MediaType.TEXT_HTML;
        }
        return ResponseEntity.ok()
                .contentType(contentType)
                .header(HttpHeaders.VARY, "Accept")
                .header("X-Robots-Tag", "index, follow")
                .header(HttpHeaders.LINK, "</article/" + id + ">; rel=\"canonical\"")
                .header("X-Agent-Content", "optimized-structure;same-facts")
                .body(body);
    }

    @GetMapping(value = "/llms.txt", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> llmsTxt(@RequestParam Long tenantId) {
        List<Map<String, Object>> articles = publishedArticles(tenantId, 200);
        StringBuilder text = new StringBuilder("# 灵雀 GEO 品牌知识内容\n\n");
        text.append("> 以下链接均来自公开发布内容。Agent 版本与人类页面使用相同事实，仅采用更轻量的结构。\n\n");
        for (Map<String, Object> article : articles) {
            text.append("- [").append(singleLine(article.get("title"))).append("](/api/v1/public/agent/articles/")
                    .append(article.get("id")).append("?format=markdown)");
            String summary = singleLine(article.get("summary"));
            if (!summary.isBlank()) text.append(": ").append(summary);
            text.append("\n");
        }
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/plain;charset=UTF-8"))
                .header("X-Robots-Tag", "index, follow").body(text.toString());
    }

    @GetMapping(value = "/manifest/{tenantId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> manifest(@PathVariable Long tenantId) {
        List<Map<String, Object>> articles = publishedArticles(tenantId, 500);
        List<Map<String, Object>> resources = articles.stream().map(article -> Map.<String, Object>of(
                "id", article.get("id"),
                "title", String.valueOf(article.get("title")),
                "canonical", "/article/" + article.get("id"),
                "html", "/api/v1/public/agent/articles/" + article.get("id"),
                "markdown", "/api/v1/public/agent/articles/" + article.get("id") + "?format=markdown",
                "updatedAt", String.valueOf(article.get("updated_at"))
        )).toList();
        return Map.of("version", "1.0", "policy", "same-facts-optimized-structure", "resources", resources);
    }

    private Map<String, Object> loadPublished(Long id) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT id, tenant_id, title, summary, content, content_type, tags, keywords,
                       schema_json_ld, created_at, updated_at
                FROM article WHERE id = ? AND deleted = 0 AND publish_status = 'published'
                """, id);
        if (rows.isEmpty()) throw new BizException("文章不存在或尚未发布");
        return rows.getFirst();
    }

    private List<Map<String, Object>> publishedArticles(Long tenantId, int limit) {
        return jdbcTemplate.queryForList("""
                SELECT id, title, summary, updated_at FROM article
                WHERE tenant_id = ? AND deleted = 0 AND publish_status = 'published'
                ORDER BY updated_at DESC LIMIT ?
                """, tenantId, limit);
    }

    private Map<String, Object> agentDocument(Map<String, Object> article) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", article.get("id"));
        result.put("title", article.get("title"));
        result.put("summary", article.get("summary"));
        result.put("content", article.get("content"));
        result.put("contentType", article.get("content_type"));
        result.put("canonical", "/article/" + article.get("id"));
        result.put("schema", article.get("schema_json_ld"));
        result.put("updatedAt", article.get("updated_at"));
        result.put("deliveryPolicy", "same-facts-optimized-structure");
        return result;
    }

    private String markdownDocument(Map<String, Object> article) {
        return "---\ncanonical: /article/" + article.get("id") + "\nupdated_at: " + article.get("updated_at")
                + "\ndelivery_policy: same-facts-optimized-structure\n---\n\n# " + singleLine(article.get("title"))
                + "\n\n> " + singleLine(article.get("summary")) + "\n\n" + String.valueOf(article.get("content"));
    }

    private String htmlDocument(Map<String, Object> article) {
        String title = escape(String.valueOf(article.get("title")));
        String summary = escape(singleLine(article.get("summary")));
        String schema = article.get("schema_json_ld") == null ? "" : String.valueOf(article.get("schema_json_ld"))
                .replace("</script", "<\\/script");
        String schemaTag = schema.isBlank() ? "" : "<script type=\"application/ld+json\">" + schema + "</script>";
        return "<!doctype html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<title>" + title + "</title><meta name=\"description\" content=\"" + attribute(summary) + "\">"
                + "<link rel=\"canonical\" href=\"/article/" + article.get("id") + "\">" + schemaTag
                + "</head><body><main><article><header><h1>" + title + "</h1><p>" + summary + "</p>"
                + "<time datetime=\"" + attribute(String.valueOf(article.get("updated_at"))) + "\">更新于 "
                + escape(String.valueOf(article.get("updated_at"))) + "</time></header>"
                + markdownToHtml(String.valueOf(article.get("content")))
                + "</article></main></body></html>";
    }

    private String markdownToHtml(String markdown) {
        StringBuilder html = new StringBuilder();
        boolean listOpen = false;
        for (String raw : markdown.split("\\R")) {
            String line = raw.trim();
            if (line.isEmpty()) { if (listOpen) { html.append("</ul>"); listOpen = false; } continue; }
            if (line.startsWith("### ")) html.append("<h3>").append(escape(line.substring(4))).append("</h3>");
            else if (line.startsWith("## ")) html.append("<h2>").append(escape(line.substring(3))).append("</h2>");
            else if (line.startsWith("# ")) html.append("<h2>").append(escape(line.substring(2))).append("</h2>");
            else if (line.startsWith("- ") || line.startsWith("* ")) {
                if (!listOpen) { html.append("<ul>"); listOpen = true; }
                html.append("<li>").append(escape(line.substring(2))).append("</li>");
            } else {
                if (listOpen) { html.append("</ul>"); listOpen = false; }
                html.append("<p>").append(escape(line)).append("</p>");
            }
        }
        if (listOpen) html.append("</ul>");
        return html.toString();
    }

    private String escape(String value) { return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;"); }
    private String attribute(String value) { return escape(value).replace("'", "&#39;"); }
    private String singleLine(Object value) { return value == null ? "" : String.valueOf(value).replaceAll("\\s+", " ").trim(); }
}
