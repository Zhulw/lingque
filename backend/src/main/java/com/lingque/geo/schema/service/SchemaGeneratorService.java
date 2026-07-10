package com.lingque.geo.schema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.schema.dto.*;
import com.lingque.geo.schema.entity.SchemaTemplateEntity;
import com.lingque.geo.schema.mapper.SchemaTemplateMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SchemaGeneratorService {

    private final SchemaTemplateMapper templateMapper;
    private final AiGateway aiGateway;
    private final TenantGuard tenantGuard;
    private final ObjectMapper objectMapper;

    public SchemaGeneratorService(
            SchemaTemplateMapper templateMapper,
            AiGateway aiGateway,
            TenantGuard tenantGuard,
            ObjectMapper objectMapper) {
        this.templateMapper = templateMapper;
        this.aiGateway = aiGateway;
        this.tenantGuard = tenantGuard;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public SchemaGenerateResponse generate(SchemaGenerateRequest req) {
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

            SchemaTemplateEntity template = new SchemaTemplateEntity();
            template.setTenantId(tenantId);
            template.setName(req.name() != null ? req.name() : req.schemaType() + " Schema");
            template.setSchemaType(req.schemaType());
            template.setContent(req.content().length() > 3000 ? req.content().substring(0, 3000) : req.content());
            template.setJsonLd(jsonLd);
            template.setIsValid(valid);
            template.setValidationMessage(valid ? "Schema 校验通过" : "Schema 格式可能存在错误");
            template.setCreatedAt(LocalDateTime.now());
            template.setUpdatedAt(LocalDateTime.now());
            template.setDeleted(0);
            templateMapper.insert(template);

            return new SchemaGenerateResponse(jsonLd, req.schemaType(), valid,
                valid ? "Schema 生成成功" : "Schema 已生成但可能存在格式问题");
        } catch (Exception e) {
            return new SchemaGenerateResponse("", req.schemaType(), false, "Schema 生成失败: " + e.getMessage());
        }
    }

    public SchemaGenerateResponse validate(SchemaValidateRequest req) {
        boolean valid = validateJsonLd(req.jsonLd());
        String message = valid ? "Schema 校验通过，格式正确" : "Schema 格式错误，请检查 JSON 结构";
        return new SchemaGenerateResponse(req.jsonLd(), "unknown", valid, message);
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
