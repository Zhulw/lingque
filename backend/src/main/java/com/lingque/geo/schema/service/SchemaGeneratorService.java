package com.lingque.geo.schema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.article.entity.ArticleEntity;
import com.lingque.geo.article.mapper.ArticleMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.schema.dto.*;
import com.lingque.geo.schema.entity.SchemaTemplateEntity;
import com.lingque.geo.schema.mapper.SchemaTemplateMapper;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class SchemaGeneratorService {

    private final SchemaTemplateMapper templateMapper;
    private final ArticleMapper articleMapper;
    private final AiGateway aiGateway;
    private final TenantGuard tenantGuard;
    private final ObjectMapper objectMapper;

    public SchemaGeneratorService(
            SchemaTemplateMapper templateMapper,
            ArticleMapper articleMapper,
            AiGateway aiGateway,
            TenantGuard tenantGuard,
            ObjectMapper objectMapper) {
        this.templateMapper = templateMapper;
        this.articleMapper = articleMapper;
        this.aiGateway = aiGateway;
        this.tenantGuard = tenantGuard;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public SchemaGenerateResponse generate(SchemaGenerateRequest req) {
        Long tenantId = tenantGuard.requireTenantId();

        SchemaGenerateResponse generated = doGenerate(req);
        if (!StringUtils.hasText(generated.jsonLd())) {
            return generated;
        }

        SchemaTemplateEntity template = new SchemaTemplateEntity();
        template.setTenantId(tenantId);
        template.setName(req.name() != null ? req.name() : req.schemaType() + " Schema");
        template.setSchemaType(req.schemaType());
        template.setContent(req.content().length() > 3000 ? req.content().substring(0, 3000) : req.content());
        template.setJsonLd(generated.jsonLd());
        template.setIsValid(generated.valid());
        template.setValidationMessage(generated.validationMessage());
        template.setCreatedAt(LocalDateTime.now());
        template.setUpdatedAt(LocalDateTime.now());
        template.setDeleted(0);
        templateMapper.insert(template);

        return generated;
    }

    private SchemaGenerateResponse doGenerate(SchemaGenerateRequest req) {
        Long tenantId = tenantGuard.requireTenantId();

        String systemPrompt = "你是 Schema.org JSON-LD 结构化数据生成专家。根据用户提供的文章内容和 Schema 类型，生成符合 Google 和 AI 搜索引擎规范的 JSON-LD 代码。仅输出合法的 JSON-LD 代码（包裹在 <script type=\"application/ld+json\"> 标签中），不要输出其他内容。";
        String userPrompt = String.format(
            "请为以下内容生成 %s 类型的 Schema.org JSON-LD 结构化数据。\n\n"
            + "文章标题/名称：%s\n"
            + "来源URL：%s\n\n"
            + "内容摘要：\n%s\n\n"
            + "要求：\n"
            + "1. 严格遵循 Schema.org 的 %s 类型规范\n"
            + "2. 包含所有必要属性和推荐属性\n"
            + "3. 输出完整可用的 JSON-LD（包含 @context 和 @type）\n"
            + "4. 用 <script type=\"application/ld+json\">...</script> 包裹",
            req.schemaType(), req.name() != null ? req.name() : "未命名",
            req.sourceUrl() != null ? req.sourceUrl() : "",
            req.content().length() > 2000 ? req.content().substring(0, 2000) : req.content(),
            req.schemaType());

        try {
            AiChatResponse resp = aiGateway.invoke(tenantId, AiScenario.CONTENT_GENERATION,
                new AiChatRequest(systemPrompt, userPrompt, Map.of()));
            String answer = resp.answer();

            String jsonLd = extractJsonLd(answer);
            boolean valid = validateJsonLd(jsonLd);

            return new SchemaGenerateResponse(jsonLd, req.schemaType(), valid,
                valid ? "Schema 生成成功" : "Schema 已生成但可能存在格式问题");
        } catch (Exception e) {
            return new SchemaGenerateResponse("", req.schemaType(), false, "Schema 生成失败: " + e.getMessage());
        }
    }

    /**
     * 为指定文章生成 Schema 并保存到文章的 schema_json_ld 字段。
     */
    @Transactional
    public SchemaGenerateResponse applyToArticle(Long articleId, String schemaType) {
        Long tenantId = tenantGuard.requireTenantId();

        ArticleEntity article = articleMapper.selectOne(
            new LambdaQueryWrapper<ArticleEntity>()
                .eq(ArticleEntity::getId, articleId)
                .eq(ArticleEntity::getTenantId, tenantId)
                .eq(ArticleEntity::getDeleted, 0));
        if (article == null) {
            throw new BizException("文章不存在");
        }

        String content = StringUtils.hasText(article.getContent()) ? article.getContent() : article.getSummary();
        if (!StringUtils.hasText(content)) {
            throw new BizException("文章内容为空，无法生成 Schema");
        }

        SchemaGenerateResponse generated = doGenerate(new SchemaGenerateRequest(
            schemaType,
            article.getTitle(),
            content,
            null
        ));

        if (!generated.valid() || !StringUtils.hasText(generated.jsonLd())) {
            return generated;
        }

        article.setSchemaJsonLd(generated.jsonLd());
        articleMapper.updateById(article);

        // 同时保存为模板，方便历史查看
        SchemaTemplateEntity template = new SchemaTemplateEntity();
        template.setTenantId(tenantId);
        template.setName((article.getTitle() != null ? article.getTitle() : "文章") + " - " + schemaType);
        template.setSchemaType(schemaType);
        template.setContent(content.length() > 3000 ? content.substring(0, 3000) : content);
        template.setJsonLd(generated.jsonLd());
        template.setIsValid(true);
        template.setValidationMessage("已绑定到文章 ID: " + articleId);
        template.setCreatedAt(LocalDateTime.now());
        template.setUpdatedAt(LocalDateTime.now());
        template.setDeleted(0);
        templateMapper.insert(template);

        return generated;
    }

    public SchemaGenerateResponse validate(SchemaValidateRequest req) {
        boolean valid = validateJsonLd(req.jsonLd());
        String message = valid ? "Schema 校验通过，格式正确" : "Schema 格式错误，请检查 JSON 结构";
        return new SchemaGenerateResponse(req.jsonLd(), "unknown", valid, message);
    }

    /**
     * 详细校验，返回字段级别的错误信息。
     */
    public SchemaValidateResponse validateDetailed(SchemaValidateRequest req) {
        String jsonLd = req.jsonLd();
        if (jsonLd == null || jsonLd.isBlank()) {
            return SchemaValidateResponse.fail("unknown", List.of(), List.of(), List.of("输入为空"));
        }

        // 尝试解析 JSON
        JsonNode node;
        try {
            node = objectMapper.readTree(jsonLd);
        } catch (Exception e) {
            return SchemaValidateResponse.fail("unknown", List.of(), List.of(), List.of("JSON 解析失败: " + e.getMessage()));
        }

        String detectedType = node.has("@type") ? node.get("@type").asText() : "unknown";
        if ("unknown".equals(detectedType)) {
            return SchemaValidateResponse.fail("unknown", List.of(), List.of(), List.of("缺少 @type 字段"));
        }

        // 查找对应类型的元数据
        SchemaTypeMeta meta = SchemaTypeMeta.all().stream()
                .filter(m -> m.type().equals(detectedType))
                .findFirst().orElse(null);

        if (meta == null) {
            boolean hasContext = node.has("@context");
            return new SchemaValidateResponse(hasContext, hasContext ? "校验通过（未识别类型但格式正确）" : "缺少 @context 字段", detectedType, List.of(), List.of(), hasContext ? List.of() : List.of("缺少 @context"));
        }

        // 检查必填字段
        List<String> missingRequired = meta.requiredFields().stream()
                .filter(field -> !node.has(field))
                .toList();

        // 检查推荐字段
        List<String> missingRecommended = meta.recommendedFields().stream()
                .filter(field -> !node.has(field))
                .toList();

        // 检查 @context
        List<String> syntaxErrors = new java.util.ArrayList<>();
        if (!node.has("@context")) {
            syntaxErrors.add("缺少 @context 字段");
        }

        return SchemaValidateResponse.fail(detectedType, missingRequired, missingRecommended, syntaxErrors);
    }

    /**
     * 删除 Schema 模板（软删除）。
     */
    public void deleteTemplate(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        SchemaTemplateEntity entity = templateMapper.selectOne(
                new LambdaQueryWrapper<SchemaTemplateEntity>()
                        .eq(SchemaTemplateEntity::getId, id)
                        .eq(SchemaTemplateEntity::getTenantId, tenantId));
        if (entity == null) {
            throw new BizException("模板不存在");
        }
        entity.setDeleted(1);
        templateMapper.updateById(entity);
    }

    public List<SchemaTemplateResponse> listTemplates() {
        Long tenantId = tenantGuard.requireTenantId();
        return templateMapper.selectList(
            new LambdaQueryWrapper<SchemaTemplateEntity>()
                .eq(SchemaTemplateEntity::getTenantId, tenantId)
                .orderByDesc(SchemaTemplateEntity::getCreatedAt)
        ).stream().map(SchemaTemplateResponse::from).toList();
    }

    public SchemaTemplateResponse getTemplate(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        SchemaTemplateEntity entity = templateMapper.selectOne(
            new LambdaQueryWrapper<SchemaTemplateEntity>()
                .eq(SchemaTemplateEntity::getId, id)
                .eq(SchemaTemplateEntity::getTenantId, tenantId));
        return entity != null ? SchemaTemplateResponse.from(entity) : null;
    }

    /**
     * 获取当前租户 Schema 使用统计。
     */
    public Map<String, Object> getStats() {
        Long tenantId = tenantGuard.requireTenantId();

        long templateCount = templateMapper.selectCount(
            new LambdaQueryWrapper<SchemaTemplateEntity>()
                .eq(SchemaTemplateEntity::getTenantId, tenantId)
                .eq(SchemaTemplateEntity::getDeleted, 0));

        long validTemplateCount = templateMapper.selectCount(
            new LambdaQueryWrapper<SchemaTemplateEntity>()
                .eq(SchemaTemplateEntity::getTenantId, tenantId)
                .eq(SchemaTemplateEntity::getDeleted, 0)
                .eq(SchemaTemplateEntity::getIsValid, true));

        long articleWithSchemaCount = articleMapper.selectCount(
            new LambdaQueryWrapper<ArticleEntity>()
                .eq(ArticleEntity::getTenantId, tenantId)
                .eq(ArticleEntity::getDeleted, 0)
                .isNotNull(ArticleEntity::getSchemaJsonLd)
                .ne(ArticleEntity::getSchemaJsonLd, ""));

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("templateCount", templateCount);
        stats.put("validTemplateCount", validTemplateCount);
        stats.put("articleWithSchemaCount", articleWithSchemaCount);
        return stats;
    }

    private String extractJsonLd(String answer) {
        if (answer == null) return "";
        int scriptStart = answer.indexOf("<script");
        int scriptEnd = answer.lastIndexOf("</script>");
        if (scriptStart >= 0 && scriptEnd > scriptStart) {
            int contentStart = answer.indexOf('>', scriptStart) + 1;
            return answer.substring(contentStart, scriptEnd).trim();
        }
        int jsonStart = answer.indexOf('{');
        int jsonEnd = answer.lastIndexOf('}');
        if (jsonStart >= 0 && jsonEnd > jsonStart) {
            return answer.substring(jsonStart, jsonEnd + 1);
        }
        return answer.trim();
    }

    private boolean validateJsonLd(String jsonLd) {
        if (jsonLd == null || jsonLd.isBlank()) return false;
        try {
            JsonNode node = objectMapper.readTree(jsonLd);
            return node.has("@context") || node.has("@type");
        } catch (Exception e) {
            return false;
        }
    }
}
