package com.lingque.geo.ai.image;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.image.ArticleImageDtos.BrandTemplate;
import com.lingque.geo.ai.image.ArticleImageDtos.GenerateRequest;
import com.lingque.geo.ai.image.ArticleImageDtos.ImagePlan;
import com.lingque.geo.ai.image.ArticleImageDtos.ImageStats;
import com.lingque.geo.ai.image.ArticleImageDtos.ImageTask;
import com.lingque.geo.ai.image.ArticleImageDtos.PlanRequest;
import com.lingque.geo.ai.image.ArticleImageDtos.TemplateRequest;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.subscription.enums.QuotaResourceType;
import com.lingque.geo.subscription.service.SubscriptionService;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ArticleImageService {
    private static final Logger log = LoggerFactory.getLogger(ArticleImageService.class);
    private static final int MAX_PLAN_ITEMS = 6;

    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;
    private final AiGateway aiGateway;
    private final ImageGenerationService imageGenerationService;
    private final SubscriptionService subscriptionService;
    private final ObjectMapper objectMapper;

    @Value("${lingque.ai.image.estimated-cost-cny:0.20}")
    private BigDecimal estimatedCostCny;

    public ArticleImageService(JdbcTemplate jdbcTemplate,
                               TenantGuard tenantGuard,
                               AiGateway aiGateway,
                               ImageGenerationService imageGenerationService,
                               SubscriptionService subscriptionService,
                               ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
        this.aiGateway = aiGateway;
        this.imageGenerationService = imageGenerationService;
        this.subscriptionService = subscriptionService;
        this.objectMapper = objectMapper;
    }

    public ImagePlan plan(Long articleId, PlanRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        requireArticle(articleId, tenantId);
        int count = request.count() == null ? 3 : Math.max(1, Math.min(MAX_PLAN_ITEMS, request.count()));
        String platform = normalizePlatform(request.platform());
        String style = normalizeStyle(request.style());
        BrandTemplate template = request.brandTemplateId() == null ? null : getTemplate(request.brandTemplateId(), tenantId);

        List<Map<String, String>> planned = requestPlanWithAi(tenantId, request, count, platform, style, template);
        if (planned.isEmpty()) {
            planned = fallbackPlan(request, count, platform, style, template);
        }

        List<ImageTask> items = new ArrayList<>();
        for (int i = 0; i < planned.size() && i < count; i++) {
            Map<String, String> item = planned.get(i);
            Long id = IdWorker.getId();
            String useType = i == 0 ? "COVER" : "SECTION";
            String size = defaultSize(platform, useType);
            jdbcTemplate.update("""
                    INSERT INTO article_image_task
                    (id, tenant_id, user_id, article_id, status, use_type, platform, style, size,
                     prompt, negative_prompt, alt_text, insert_after, provider, model, ai_disclosure)
                    VALUES (?, ?, ?, ?, 'PLANNED', ?, ?, ?, ?, ?, ?, ?, ?, 'qwen', ?, 'AI生成·创意示意图')
                    """, id, tenantId, userId, articleId, useType, platform, style, size,
                    item.get("prompt"), item.get("negativePrompt"), item.get("altText"), item.get("insertAfter"),
                    "wanx2.1-t2i-turbo");
            items.add(getTask(id, tenantId));
        }
        return new ImagePlan(items, items.size(), platform, style);
    }

    public ImageTask generate(Long articleId, GenerateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        requireArticle(articleId, tenantId);
        if (!subscriptionService.checkAndConsumeQuota(tenantId, QuotaResourceType.AI_IMAGE_GENERATE.getCode(), 1)) {
            throw new BizException("AI 生图额度不足，请升级套餐或等待额度重置");
        }

        String platform = normalizePlatform(request.platform());
        String style = normalizeStyle(request.style());
        String useType = normalizeUseType(request.useType());
        String size = normalizeSize(request.size(), platform, useType);
        BrandTemplate template = request.brandTemplateId() == null ? null : getTemplate(request.brandTemplateId(), tenantId);
        String prompt = enrichPrompt(request.prompt(), style, platform, template);
        String negativePrompt = mergeNegativePrompt(request.negativePrompt(), template);
        Long id = IdWorker.getId();
        jdbcTemplate.update("""
                INSERT INTO article_image_task
                (id, tenant_id, user_id, article_id, source_task_id, status, use_type, platform, style, size,
                 prompt, negative_prompt, alt_text, insert_after, provider, model, ai_disclosure)
                VALUES (?, ?, ?, ?, ?, 'QUEUED', ?, ?, ?, ?, ?, ?, ?, ?, 'qwen', ?, 'AI生成·创意示意图')
                """, id, tenantId, userId, articleId, request.sourceTaskId(), useType, platform, style, size,
                prompt, negativePrompt, safeAlt(request.altText()), request.insertAfter(), "wanx2.1-t2i-turbo");

        CompletableFuture.runAsync(() -> execute(id, tenantId, userId));
        return getTask(id, tenantId);
    }

    public ImageTask generatePlanned(Long taskId) {
        Long tenantId = tenantGuard.requireTenantId();
        ImageTask planned = getTask(taskId, tenantId);
        return generate(Long.valueOf(planned.articleId()), new GenerateRequest(
                planned.prompt(), planned.negativePrompt(), planned.altText(), planned.insertAfter(),
                planned.useType(), planned.platform(), planned.style(), planned.size(), null, taskId));
    }

    public ImageTask regenerate(Long taskId) {
        Long tenantId = tenantGuard.requireTenantId();
        ImageTask source = getTask(taskId, tenantId);
        return generate(Long.valueOf(source.articleId()), new GenerateRequest(
                source.prompt(), source.negativePrompt(), source.altText(), source.insertAfter(),
                source.useType(), source.platform(), source.style(), source.size(), null, taskId));
    }

    public List<ImageTask> list(Long articleId) {
        Long tenantId = tenantGuard.requireTenantId();
        requireArticle(articleId, tenantId);
        return jdbcTemplate.query("""
                SELECT * FROM article_image_task
                WHERE tenant_id = ? AND article_id = ? AND deleted = 0
                ORDER BY created_at DESC LIMIT 100
                """, this::mapTask, tenantId, articleId);
    }

    public ImageTask get(Long taskId) {
        return getTask(taskId, tenantGuard.requireTenantId());
    }

    public void remove(Long taskId) {
        Long tenantId = tenantGuard.requireTenantId();
        int updated = jdbcTemplate.update("UPDATE article_image_task SET deleted = 1, updated_at = NOW() WHERE id = ? AND tenant_id = ? AND deleted = 0", taskId, tenantId);
        if (updated == 0) throw new BizException("图片任务不存在");
    }

    public ImageTask markUsed(Long taskId) {
        Long tenantId = tenantGuard.requireTenantId();
        int updated = jdbcTemplate.update("""
                UPDATE article_image_task SET used_count = used_count + 1, last_used_at = NOW(), updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND status = 'SUCCEEDED' AND deleted = 0
                """, taskId, tenantId);
        if (updated == 0) throw new BizException("图片尚未生成完成或任务不存在");
        return getTask(taskId, tenantId);
    }

    public ImageStats stats(Long articleId) {
        Long tenantId = tenantGuard.requireTenantId();
        requireArticle(articleId, tenantId);
        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*) total,
                       COUNT(*) FILTER (WHERE status = 'SUCCEEDED') succeeded,
                       COUNT(*) FILTER (WHERE status = 'FAILED') failed,
                       COALESCE(SUM(used_count), 0) used_count,
                       COALESCE(SUM(estimated_cost), 0) estimated_cost
                FROM article_image_task WHERE tenant_id = ? AND article_id = ? AND deleted = 0
                """, (rs, rowNum) -> new ImageStats(rs.getLong("total"), rs.getLong("succeeded"),
                rs.getLong("failed"), rs.getLong("used_count"), rs.getBigDecimal("estimated_cost"), "CNY"), tenantId, articleId);
    }

    public BrandTemplate createTemplate(TemplateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        Long id = IdWorker.getId();
        try {
            jdbcTemplate.update("""
                    INSERT INTO brand_image_template
                    (id, tenant_id, user_id, name, style_prompt, negative_prompt, primary_color, platform)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """, id, tenantId, userId, request.name().trim(), request.stylePrompt().trim(),
                    request.negativePrompt(), request.primaryColor(), normalizePlatform(request.platform()));
        } catch (Exception e) {
            throw new BizException("品牌视觉模板名称已存在或数据不合法");
        }
        return getTemplate(id, tenantId);
    }

    public List<BrandTemplate> listTemplates() {
        Long tenantId = tenantGuard.requireTenantId();
        return jdbcTemplate.query("""
                SELECT id, name, style_prompt, negative_prompt, primary_color, platform, created_at
                FROM brand_image_template WHERE tenant_id = ? AND deleted = 0 ORDER BY created_at DESC
                """, (rs, rowNum) -> mapTemplate(rs), tenantId);
    }

    public void removeTemplate(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        int updated = jdbcTemplate.update("UPDATE brand_image_template SET deleted = 1, updated_at = NOW() WHERE id = ? AND tenant_id = ? AND deleted = 0", id, tenantId);
        if (updated == 0) throw new BizException("品牌视觉模板不存在");
    }

    private void execute(Long id, Long tenantId, Long userId) {
        long startedAt = System.currentTimeMillis();
        try {
            UserContext.setTenantId(tenantId);
            UserContext.setUserId(userId);
            jdbcTemplate.update("UPDATE article_image_task SET status = 'RUNNING', updated_at = NOW() WHERE id = ? AND status = 'QUEUED'", id);
            ImageTask task = getTask(id, tenantId);
            String providerPrompt = task.prompt() + "\n负面要求：" + task.negativePrompt();
            ImageGenerationService.GeneratedImage image = imageGenerationService.generateImageAsset(
                    providerPrompt, task.size(), safeFileName(task.altText()));
            jdbcTemplate.update("""
                    UPDATE article_image_task
                    SET status = 'SUCCEEDED', file_id = ?, image_url = ?, provider = ?, model = ?,
                        duration_ms = ?, estimated_cost = ?, updated_at = NOW(), error_message = NULL
                    WHERE id = ? AND tenant_id = ?
                    """, image.fileId(), image.fileUrl(), image.provider(), image.model(),
                    System.currentTimeMillis() - startedAt, estimatedCostCny, id, tenantId);
        } catch (Exception e) {
            log.warn("文章生图任务失败 taskId={}: {}", id, e.getMessage());
            jdbcTemplate.update("""
                    UPDATE article_image_task SET status = 'FAILED', error_message = ?, duration_ms = ?, updated_at = NOW()
                    WHERE id = ? AND tenant_id = ?
                    """, truncate(e.getMessage(), 1000), System.currentTimeMillis() - startedAt, id, tenantId);
            subscriptionService.refundQuota(tenantId, QuotaResourceType.AI_IMAGE_GENERATE.getCode(), 1);
        } finally {
            UserContext.clear();
        }
    }

    private List<Map<String, String>> requestPlanWithAi(Long tenantId, PlanRequest request, int count,
                                                        String platform, String style, BrandTemplate template) {
        String system = """
                你是旅行与品牌内容的视觉策划师。为文章输出可执行的配图计划。
                第一张必须是封面，其余是段落插图。画面不得出现文字、水印、Logo，不得把虚构设施冒充实拍。
                严格输出 JSON：{"images":[{"altText":"无障碍描述","prompt":"具体画面提示词","negativePrompt":"禁止元素","insertAfter":"正文中的真实标题或开头"}]}
                """;
        String user = "平台=" + platform + "\n风格=" + style + "\n品牌模板="
                + (template == null ? "无" : template.stylePrompt()) + "\n标题=" + nullToEmpty(request.title())
                + "\n摘要=" + nullToEmpty(request.summary()) + "\n正文=" + truncate(request.content(), 12000)
                + "\n请规划 " + count + " 张图。";
        try {
            AiChatResponse response = aiGateway.invoke(tenantId, AiScenario.CONTENT_GENERATION,
                    new AiChatRequest(system, user, Map.of("temperature", 0.35)), null);
            String json = extractJson(response.answer());
            Map<String, Object> root = objectMapper.readValue(json, new TypeReference<>() {});
            Object images = root.get("images");
            if (!(images instanceof List<?> list)) return List.of();
            List<Map<String, String>> result = new ArrayList<>();
            for (Object raw : list) {
                if (!(raw instanceof Map<?, ?> map)) continue;
                String prompt = value(map.get("prompt"));
                if (!StringUtils.hasText(prompt)) continue;
                Map<String, String> item = new LinkedHashMap<>();
                item.put("prompt", enrichPrompt(prompt, style, platform, template));
                item.put("negativePrompt", mergeNegativePrompt(value(map.get("negativePrompt")), template));
                item.put("altText", safeAlt(value(map.get("altText"))));
                item.put("insertAfter", value(map.get("insertAfter")));
                result.add(item);
            }
            return result;
        } catch (Exception e) {
            log.warn("AI 配图规划失败，使用规则兜底: {}", e.getMessage());
            return List.of();
        }
    }

    private List<Map<String, String>> fallbackPlan(PlanRequest request, int count, String platform,
                                                    String style, BrandTemplate template) {
        List<String> headings = request.content().lines()
                .map(String::trim).filter(line -> line.matches("^#{2,3}\\s+.+"))
                .map(line -> line.replaceFirst("^#{2,3}\\s+", "")).limit(Math.max(0, count - 1)).toList();
        List<Map<String, String>> result = new ArrayList<>();
        String topic = StringUtils.hasText(request.title()) ? request.title() : "文章主题";
        result.add(planItem(enrichPrompt(topic + "主题封面，主体明确，留白自然，高级内容封面构图", style, platform, template),
                mergeNegativePrompt(null, template), topic + "封面", "开头"));
        for (String heading : headings) {
            result.add(planItem(enrichPrompt(heading + "对应场景，内容真实自然，细节丰富", style, platform, template),
                    mergeNegativePrompt(null, template), heading + "配图", heading));
        }
        while (result.size() < count) {
            result.add(planItem(enrichPrompt(topic + "相关场景插图，专业、自然、可信", style, platform, template),
                    mergeNegativePrompt(null, template), topic + "配图", "结尾"));
        }
        return result;
    }

    private Map<String, String> planItem(String prompt, String negative, String alt, String insertAfter) {
        Map<String, String> item = new LinkedHashMap<>();
        item.put("prompt", prompt); item.put("negativePrompt", negative);
        item.put("altText", alt); item.put("insertAfter", insertAfter);
        return item;
    }

    private ImageTask getTask(Long id, Long tenantId) {
        List<ImageTask> rows = jdbcTemplate.query("SELECT * FROM article_image_task WHERE id = ? AND tenant_id = ? AND deleted = 0",
                this::mapTask, id, tenantId);
        if (rows.isEmpty()) throw new BizException("图片任务不存在");
        return rows.get(0);
    }

    private ImageTask mapTask(ResultSet rs, int rowNum) throws SQLException {
        return new ImageTask(String.valueOf(rs.getLong("id")), String.valueOf(rs.getLong("article_id")),
                rs.getString("status"), rs.getString("use_type"), rs.getString("platform"), rs.getString("style"),
                rs.getString("size"), rs.getString("prompt"), rs.getString("negative_prompt"),
                rs.getString("alt_text"), rs.getString("insert_after"), rs.getString("image_url"),
                rs.getString("ai_disclosure"), rs.getBigDecimal("estimated_cost"),
                rs.getObject("duration_ms") == null ? null : rs.getLong("duration_ms"), rs.getString("error_message"),
                rs.getObject("created_at", OffsetDateTime.class), rs.getObject("updated_at", OffsetDateTime.class));
    }

    private BrandTemplate getTemplate(Long id, Long tenantId) {
        List<BrandTemplate> rows = jdbcTemplate.query("""
                SELECT id, name, style_prompt, negative_prompt, primary_color, platform, created_at
                FROM brand_image_template WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, (rs, rowNum) -> mapTemplate(rs), id, tenantId);
        if (rows.isEmpty()) throw new BizException("品牌视觉模板不存在");
        return rows.get(0);
    }

    private BrandTemplate mapTemplate(ResultSet rs) throws SQLException {
        return new BrandTemplate(String.valueOf(rs.getLong("id")), rs.getString("name"), rs.getString("style_prompt"),
                rs.getString("negative_prompt"), rs.getString("primary_color"), rs.getString("platform"),
                rs.getObject("created_at", OffsetDateTime.class));
    }

    private void requireArticle(Long articleId, Long tenantId) {
        if (articleId == null) throw new BizException("文章 ID 不能为空");
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM article WHERE id = ? AND tenant_id = ? AND deleted = 0",
                Integer.class, articleId, tenantId);
        if (count == null || count == 0) throw new BizException("文章不存在或无权访问");
    }

    private String enrichPrompt(String prompt, String style, String platform, BrandTemplate template) {
        String styleText = switch (style) {
            case "PREMIUM_COMMERCIAL" -> "高级商业摄影，克制配色，柔和自然光，品牌杂志质感";
            case "SOCIAL_NOTE" -> "旅行种草笔记风，真实生活感，明亮自然，细节丰富";
            case "CHINESE_ILLUSTRATION" -> "现代国风插画，雅致色彩，细腻笔触";
            case "HAND_DRAWN_MAP" -> "手绘旅行攻略地图风，清晰空间层次，不出现文字";
            default -> "真实旅行摄影，自然光，可信、自然、高质感";
        };
        String platformText = "CTRIP".equals(platform) ? "适合携程旅行笔记的视觉表达" : "适合内容平台发布";
        String templateText = template == null ? "" : "，品牌视觉要求：" + template.stylePrompt()
                + (StringUtils.hasText(template.primaryColor()) ? "，主色调 " + template.primaryColor() : "");
        return truncate(prompt.trim() + "，" + styleText + "，" + platformText + templateText
                + "，画面不出现任何文字、水印、Logo，AI生成创意示意图", 1800);
    }

    private String mergeNegativePrompt(String input, BrandTemplate template) {
        String base = "文字，水印，Logo，商标，低清晰度，畸形人物，虚假宣传，错误地标";
        if (StringUtils.hasText(input)) base += "，" + input.trim();
        if (template != null && StringUtils.hasText(template.negativePrompt())) base += "，" + template.negativePrompt();
        return truncate(base, 1000);
    }

    private String normalizePlatform(String value) {
        String normalized = StringUtils.hasText(value) ? value.trim().toUpperCase(Locale.ROOT) : "GENERAL";
        return List.of("GENERAL", "CTRIP", "XIAOHONGSHU", "WECHAT", "WEBSITE").contains(normalized) ? normalized : "GENERAL";
    }

    private String normalizeStyle(String value) {
        String normalized = StringUtils.hasText(value) ? value.trim().toUpperCase(Locale.ROOT) : "TRAVEL_PHOTO";
        return List.of("TRAVEL_PHOTO", "PREMIUM_COMMERCIAL", "SOCIAL_NOTE", "CHINESE_ILLUSTRATION", "HAND_DRAWN_MAP").contains(normalized)
                ? normalized : "TRAVEL_PHOTO";
    }

    private String normalizeUseType(String value) {
        return "COVER".equalsIgnoreCase(value) ? "COVER" : "SECTION";
    }

    private String normalizeSize(String value, String platform, String useType) {
        List<String> allowed = List.of("1024*1024", "720*1280", "1280*720", "576*1024", "1024*576");
        return StringUtils.hasText(value) && allowed.contains(value.trim()) ? value.trim() : defaultSize(platform, useType);
    }

    private String defaultSize(String platform, String useType) {
        if ("CTRIP".equals(platform) || "XIAOHONGSHU".equals(platform)) return "720*1280";
        if ("WECHAT".equals(platform) || "WEBSITE".equals(platform) || "COVER".equals(useType)) return "1280*720";
        return "1024*1024";
    }

    private String safeAlt(String value) {
        return truncate(StringUtils.hasText(value) ? value.trim() : "AI生成配图", 300);
    }

    private String safeFileName(String value) {
        return safeAlt(value).replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private String extractJson(String value) {
        if (!StringUtils.hasText(value)) return "{}";
        int start = value.indexOf('{'); int end = value.lastIndexOf('}');
        return start >= 0 && end > start ? value.substring(start, end + 1) : value;
    }

    private String value(Object value) { return value == null ? "" : String.valueOf(value); }
    private String nullToEmpty(String value) { return value == null ? "" : value; }
    private String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }
}
