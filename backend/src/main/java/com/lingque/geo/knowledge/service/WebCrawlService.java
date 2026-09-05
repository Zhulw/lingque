package com.lingque.geo.knowledge.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.progress.TaskProgressService;
import com.lingque.geo.knowledge.dto.WebCrawlRequest;
import com.lingque.geo.knowledge.dto.WebCrawlResult;
import com.lingque.geo.knowledge.dto.WebCrawlTaskResponse;
import com.lingque.geo.knowledge.dto.WebCrawlResult.ExtractedKnowledgeItem;
import com.lingque.geo.knowledge.entity.WebCrawlTaskEntity;
import com.lingque.geo.knowledge.mapper.WebCrawlTaskMapper;
import com.lingque.geo.knowledge.security.PublicHttpUrlValidator;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

@Service
public class WebCrawlService {

    private static final Logger log = LoggerFactory.getLogger(WebCrawlService.class);

    private static final Pattern JSON_ARRAY_PATTERN = Pattern.compile("\\[[\\s\\S]*]");

    private static final int MAX_URLS = 10;
    private static final int MAX_RETRIES = 2;
    private static final int MAX_REDIRECTS = 5;
    private static final long RETRY_BASE_MS = 1_000L;
    private static final int MAX_BODY_LENGTH = 8_000;

    private static final List<String> USER_AGENTS = List.of(
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:121.0) Gecko/20100101 Firefox/121.0",
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.2 Safari/605.1.15"
    );

    private final AiGateway aiGateway;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final WebCrawlTaskMapper taskMapper;
    private final TaskProgressService taskProgressService;
    private final TenantGuard tenantGuard;
    private final java.util.concurrent.ExecutorService crawlExecutor =
            new java.util.concurrent.ThreadPoolExecutor(
                    3, 6, 60L, java.util.concurrent.TimeUnit.SECONDS,
                    new java.util.concurrent.ArrayBlockingQueue<>(100),
                    new java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy());
    private final Map<Long, java.util.concurrent.Semaphore> tenantTaskLimits =
            new java.util.concurrent.ConcurrentHashMap<>();

    // Thread-safe bounded cache (replaces the unsynchronized LinkedHashMap LRU).
    private final Cache<String, CacheEntry> contentCache = Caffeine.newBuilder()
            .maximumSize(100)
            .expireAfterWrite(java.time.Duration.ofMinutes(5))
            .build();

    public WebCrawlService(
            AiGateway aiGateway,
            JdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper,
            WebCrawlTaskMapper taskMapper,
            TaskProgressService taskProgressService,
            TenantGuard tenantGuard) {
        this.aiGateway = aiGateway;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.taskMapper = taskMapper;
        this.taskProgressService = taskProgressService;
        this.tenantGuard = tenantGuard;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    /**
     * 创建网页采集任务并异步执行抓取。
     */
    @Transactional
    public WebCrawlTaskResponse createAndRun(WebCrawlRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();

        List<String> urls = normalizeUrls(request.urls());
        if (urls.isEmpty()) {
            throw new BizException("请输入至少一个 URL");
        }
        if (urls.size() > MAX_URLS) {
            throw new BizException("单次最多采集 " + MAX_URLS + " 个 URL");
        }

        Long bpId = parseBrandProfileId(request.brandProfileId());

        WebCrawlTaskEntity task = new WebCrawlTaskEntity();
        task.tenantId = tenantId;
        task.userId = userId;
        task.brandProfileId = bpId;
        task.name = buildTaskName(urls);
        task.urlsJson = toJson(urls);
        task.status = "PENDING";
        task.totalUrls = urls.size();
        task.completedUrls = 0;
        task.extractedItems = 0;
        task.importedItems = 0;
        task.progress = 0;
        task.progressStage = "pending";
        task.deleted = 0;
        taskMapper.insert(task);

        AsyncContext ctx = AsyncContext.capture();
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    CompletableFuture.runAsync(() -> runCrawl(task.id, ctx), crawlExecutor);
                }
            });
        } else {
            CompletableFuture.runAsync(() -> runCrawl(task.id, ctx), crawlExecutor);
        }

        return toResponse(task, null);
    }

    /**
     * 用户确认后批量导入选中的知识项，跳过重复标题。
     */
    @Transactional
    public Map<String, Object> importItems(List<ImportItemRequest> items, String brandProfileId) {
        Long tenantId = tenantGuard.requireTenantId();
        if (items == null || items.isEmpty()) {
            throw new BizException("没有可导入的知识项");
        }

        Long bpId = parseBrandProfileId(brandProfileId);

        // 查询当前租户/品牌下已存在的知识项标题，用于冲突检测
        List<String> existingTitles = jdbcTemplate.queryForList("""
                SELECT LOWER(TRIM(title)) FROM brand_knowledge_item
                WHERE tenant_id = ? AND brand_profile_id IS NOT DISTINCT FROM ? AND deleted = 0 AND status = 'active'
                """, String.class, tenantId, bpId);
        Set<String> existingTitleSet = new HashSet<>(existingTitles);

        int imported = 0;
        int skipped = 0;
        for (ImportItemRequest item : items) {
            if (!StringUtils.hasText(item.title()) || !StringUtils.hasText(item.content())) {
                continue;
            }
            String normalizedTitle = item.title().trim().toLowerCase();
            if (existingTitleSet.contains(normalizedTitle)) {
                skipped++;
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
            existingTitleSet.add(normalizedTitle);
            imported++;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("importedCount", imported);
        result.put("skippedDuplicateCount", skipped);
        return result;
    }

    public WebCrawlTaskResponse getTask(Long taskId) {
        Long tenantId = tenantGuard.requireTenantId();
        WebCrawlTaskEntity task = taskMapper.selectById(taskId);
        if (task == null || !Objects.equals(task.tenantId, tenantId)) {
            throw new BizException("任务不存在");
        }
        List<WebCrawlResult> results = parseResults(task.resultJson);
        return toResponse(task, results);
    }

    // ─────────────── private async helpers ───────────────

    private void runCrawl(Long taskId, AsyncContext ctx) {
        ctx.apply();
        String taskKey = "webcrawl:" + taskId;
        java.util.concurrent.Semaphore tenantLimit = tenantTaskLimits.computeIfAbsent(
                ctx.tenantId() == null ? 0L : ctx.tenantId(),
                ignored -> new java.util.concurrent.Semaphore(3));
        boolean tenantAcquired = false;
        try {
            tenantLimit.acquire();
            tenantAcquired = true;
            WebCrawlTaskEntity task = taskMapper.selectById(taskId);
            if (task == null) {
                log.warn("网页采集任务不存在, taskId={}", taskId);
                return;
            }

            task.status = "RUNNING";
            task.progress = 0;
            task.progressStage = "running";
            taskMapper.updateById(task);
            taskProgressService.start(taskKey, "开始采集网页");

            List<String> urls = fromJson(task.urlsJson);
            int total = urls.size();
            List<WebCrawlResult> results = new ArrayList<>();
            int completed = 0;
            int extractedItems = 0;

            for (String url : urls) {
                taskProgressService.stage(taskKey, "running", (completed * 100) / Math.max(1, total),
                        String.format("正在采集 %d/%d: %s", completed + 1, total, truncate(url, 60)));

                try {
                    WebCrawlResult result = crawlAndExtractWithRetry(url, task.tenantId);
                    results.add(result);
                    extractedItems += result.items().size();
                } catch (Exception e) {
                    log.warn("抓取 URL 失败: {}", url, e);
                    results.add(new WebCrawlResult(url, "抓取失败: " + e.getMessage(), List.of()));
                }

                completed++;
                task.completedUrls = completed;
                task.extractedItems = extractedItems;
                task.progress = (completed * 100) / Math.max(1, total);
                task.progressStage = "running";
                taskMapper.updateById(task);
            }

            task.status = "COMPLETED";
            task.progress = 100;
            task.progressStage = "complete";
            task.resultJson = toJson(results);
            taskMapper.updateById(task);
            taskProgressService.complete(taskKey,
                    String.format("采集完成，共 %d 个 URL，提取 %d 条知识", total, extractedItems));
        } catch (Exception e) {
            log.error("网页采集任务执行失败, taskId={}", taskId, e);
            try {
                WebCrawlTaskEntity task = taskMapper.selectById(taskId);
                if (task != null) {
                    task.status = "FAILED";
                    task.errorMessage = e.getMessage();
                    taskMapper.updateById(task);
                }
            } catch (Exception ex) {
                log.warn("更新任务失败状态失败", ex);
            }
            taskProgressService.fail(taskKey, "任务执行失败: " + e.getMessage());
        } finally {
            if (tenantAcquired) tenantLimit.release();
            UserContext.clear();
        }
    }

    @jakarta.annotation.PreDestroy
    public void shutdownExecutor() {
        crawlExecutor.shutdownNow();
    }

    private WebCrawlResult crawlAndExtractWithRetry(String url, Long tenantId) throws Exception {
        Exception lastError = null;
        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
            try {
                return crawlAndExtract(url, tenantId);
            } catch (Exception e) {
                lastError = e;
                log.warn("URL 抓取失败，准备重试, url={}, attempt={}", url, attempt, e);
                if (attempt < MAX_RETRIES) {
                    Thread.sleep(RETRY_BASE_MS * (1L << attempt));
                }
            }
        }
        throw lastError != null ? lastError : new BizException("抓取失败");
    }

    private WebCrawlResult crawlAndExtract(String url, Long tenantId) throws Exception {
        // Cache lookup — Caffeine guarantees thread-safety.
        CacheEntry cached = contentCache.getIfPresent(url);
        String bodyText;
        String pageTitle;
        if (cached != null) {
            bodyText = cached.bodyText();
            pageTitle = cached.pageTitle();
        } else {
            HttpResponse<String> response = fetchHtml(url);

            // Treat 4xx/5xx as errors immediately — do not silently consume error pages as valid content.
            if (response.statusCode() >= 400) {
                throw new BizException("HTTP " + response.statusCode());
            }

            // For 3xx that somehow bypassed the redirect loop (should not happen with NEVER redirect),
            // treat as error rather than silently returning the error body.
            if (isRedirect(response.statusCode())) {
                throw new BizException("Unexpected redirect response: HTTP " + response.statusCode());
            }

            String html = response.body();
            Document doc = Jsoup.parse(html, url);
            pageTitle = doc.title();
            if (!StringUtils.hasText(pageTitle)) {
                pageTitle = url;
            }

            doc.select("script, style, nav, footer, header, aside, .sidebar, .menu, .nav, .footer, .header").remove();
            bodyText = doc.body() != null ? doc.body().text() : doc.text();
            if (!StringUtils.hasText(bodyText)) {
                return new WebCrawlResult(url, pageTitle, List.of());
            }

            contentCache.put(url, new CacheEntry(bodyText, pageTitle, System.currentTimeMillis()));
        }

        if (bodyText.length() > MAX_BODY_LENGTH) {
            bodyText = bodyText.substring(0, MAX_BODY_LENGTH);
        }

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

        List<ExtractedKnowledgeItem> items = parseAiResponse(aiResponse.answer());
        return new WebCrawlResult(url, pageTitle, items);
    }

    private HttpResponse<String> fetchHtml(String url) throws Exception {
        URI current = PublicHttpUrlValidator.validate(url);

        for (int redirectCount = 0; redirectCount <= MAX_REDIRECTS; redirectCount++) {
            String userAgent = USER_AGENTS.get((int) (System.currentTimeMillis() % USER_AGENTS.size()));
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(current)
                    .timeout(Duration.ofSeconds(30))
                    .header("User-Agent", userAgent)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .header("Cache-Control", "max-age=0")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    httpRequest,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (!isRedirect(response.statusCode())) {
                return response;
            }

            if (redirectCount == MAX_REDIRECTS) {
                throw new BizException("网页重定向次数过多");
            }

            String location = response.headers()
                    .firstValue("location")
                    .orElseThrow(() -> new BizException("网页重定向缺少目标地址"));
            current = PublicHttpUrlValidator.validate(current.resolve(location).toString());
        }

        throw new BizException("网页重定向次数过多");
    }

    // ─────────────── private static helpers ───────────────

    private List<String> normalizeUrls(List<String> urls) {
        if (urls == null) {
            return List.of();
        }

        Set<String> normalized = new LinkedHashSet<>();
        for (String rawUrl : urls) {
            if (!StringUtils.hasText(rawUrl)) {
                continue;
            }
            normalized.add(PublicHttpUrlValidator.validate(rawUrl).toASCIIString());
        }
        return List.copyOf(normalized);
    }

    private boolean isRedirect(int statusCode) {
        return statusCode == 301
                || statusCode == 302
                || statusCode == 303
                || statusCode == 307
                || statusCode == 308;
    }

    private Long parseBrandProfileId(String brandProfileId) {
        if (!StringUtils.hasText(brandProfileId)) return null;
        try {
            return Long.parseLong(brandProfileId);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String buildTaskName(List<String> urls) {
        if (urls.isEmpty()) return "网页采集任务";
        String first = urls.get(0);
        return "网页采集 - " + truncate(first, 50);
    }

    private List<WebCrawlResult> parseResults(String resultJson) {
        if (!StringUtils.hasText(resultJson)) return List.of();
        try {
            return objectMapper.readValue(resultJson, new TypeReference<List<WebCrawlResult>>() {});
        } catch (Exception e) {
            log.warn("解析任务结果 JSON 失败", e);
            return List.of();
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            log.warn("JSON 序列化失败", e);
            return "[]";
        }
    }

    private List<String> fromJson(String json) {
        if (!StringUtils.hasText(json)) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.warn("JSON 反序列化失败", e);
            return List.of();
        }
    }

    private WebCrawlTaskResponse toResponse(WebCrawlTaskEntity task, List<WebCrawlResult> results) {
        List<String> urls = fromJson(task.urlsJson);
        DateTimeFormatter formatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
        return new WebCrawlTaskResponse(
                task.id,
                task.tenantId,
                task.brandProfileId,
                task.name,
                urls,
                task.status,
                task.totalUrls,
                task.completedUrls,
                task.extractedItems,
                task.importedItems,
                task.progress,
                task.progressStage,
                results,
                task.errorMessage,
                task.createdAt != null ? task.createdAt.format(formatter) : null,
                task.updatedAt != null ? task.updatedAt.format(formatter) : null
        );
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
            String json = answer.trim();

            if (json.startsWith("```")) {
                int start = json.indexOf('[');
                int end = json.lastIndexOf(']');
                if (start >= 0 && end > start) {
                    json = json.substring(start, end + 1);
                }
            }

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

    private String truncate(String value, int maxLength) {
        if (value == null) return "";
        return value.length() > maxLength ? value.substring(0, maxLength) + "..." : value;
    }

    private record AsyncContext(Long userId, Long tenantId, String role, String username) {
        static AsyncContext capture() {
            return new AsyncContext(
                    UserContext.getUserId(),
                    UserContext.getTenantId(),
                    UserContext.getRole(),
                    UserContext.getUsername()
            );
        }

        void apply() {
            UserContext.clear();
            if (userId != null) UserContext.setUserId(userId);
            if (tenantId != null) UserContext.setTenantId(tenantId);
            if (role != null) UserContext.setRole(role);
            if (username != null) UserContext.setUsername(username);
        }
    }

    private record CacheEntry(String bodyText, String pageTitle, long timestamp) {}

    public record ImportItemRequest(
            String category,
            String title,
            String content,
            String sourceName,
            Integer confidenceScore
    ) {}
}
