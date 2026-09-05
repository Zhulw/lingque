package com.lingque.geo.monitoring.contenthealth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.monitoring.contenthealth.dto.*;
import com.lingque.geo.monitoring.contenthealth.entity.ContentHealthAuditEntity;
import com.lingque.geo.monitoring.contenthealth.mapper.ContentHealthAuditMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContentHealthService {

    private final ContentHealthAuditMapper auditMapper;
    private final AiGateway aiGateway;
    private final TenantGuard tenantGuard;
    private final ObjectMapper objectMapper;

    public ContentHealthService(
            ContentHealthAuditMapper auditMapper,
            AiGateway aiGateway,
            TenantGuard tenantGuard,
            ObjectMapper objectMapper) {
        this.auditMapper = auditMapper;
        this.aiGateway = aiGateway;
        this.tenantGuard = tenantGuard;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ContentHealthReportResponse audit(ContentHealthAuditRequest req) {
        Long tenantId = tenantGuard.requireTenantId();
        return performAudit(tenantId, req);
    }

    @Transactional
    public List<ContentHealthReportResponse> batchAudit(List<ContentHealthAuditRequest> requests) {
        Long tenantId = tenantGuard.requireTenantId();
        List<ContentHealthReportResponse> results = new ArrayList<>();
        for (ContentHealthAuditRequest req : requests) {
            results.add(performAudit(tenantId, req));
        }
        return results;
    }

    public List<ContentHealthReportResponse> listReports() {
        Long tenantId = tenantGuard.requireTenantId();
        return auditMapper.selectList(
            new LambdaQueryWrapper<ContentHealthAuditEntity>()
                .eq(ContentHealthAuditEntity::getTenantId, tenantId)
                .orderByDesc(ContentHealthAuditEntity::getCreatedAt)
        ).stream().map(ContentHealthReportResponse::from).toList();
    }

    public ContentHealthReportResponse getReport(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        ContentHealthAuditEntity entity = auditMapper.selectOne(
            new LambdaQueryWrapper<ContentHealthAuditEntity>()
                .eq(ContentHealthAuditEntity::getId, id)
                .eq(ContentHealthAuditEntity::getTenantId, tenantId));
        return entity != null ? ContentHealthReportResponse.from(entity) : null;
    }

    public double getAverageScore() {
        Long tenantId = tenantGuard.requireTenantId();
        List<ContentHealthAuditEntity> audits = auditMapper.selectList(
            new LambdaQueryWrapper<ContentHealthAuditEntity>()
                .eq(ContentHealthAuditEntity::getTenantId, tenantId)
                .eq(ContentHealthAuditEntity::getStatus, "COMPLETED"));
        if (audits.isEmpty()) return 0;
        return audits.stream()
            .filter(a -> a.getTotalScore() != null)
            .mapToInt(ContentHealthAuditEntity::getTotalScore)
            .average().orElse(0);
    }

    private ContentHealthReportResponse performAudit(Long tenantId, ContentHealthAuditRequest req) {
        String systemPrompt = "你是内容健康评分专家，负责评估网页内容对AI搜索引擎优化（GEO）的友好程度。仅输出JSON，不要输出其他内容。";
        String userPrompt = String.format(
            "请对以下内容进行健康评分（每个维度0-20分，满分100分），并给出改进建议。\n\n"
            + "标题：%s\n\n内容：\n%s\n\n"
            + "评分维度：\n"
            + "1. structure_score: 结构化程度（标题层级、列表/表格使用、Schema标记）\n"
            + "2. authority_score: 权威性信号（数据引用、专家引述、来源标注）\n"
            + "3. entity_clarity_score: 实体清晰度（品牌实体明确提及、专有名词使用）\n"
            + "4. qa_match_score: 问答匹配度（内容是否直接回答用户可能的提问）\n"
            + "5. freshness_score: 时效性（内容新鲜度、数据更新频率）\n\n"
            + "请以JSON格式输出，包含：\n"
            + "- structure_score, authority_score, entity_clarity_score, qa_match_score, freshness_score (各为整数0-20)\n"
            + "- structure_suggestion, authority_suggestion, entity_clarity_suggestion, qa_match_suggestion, freshness_suggestion (各为一句话改进建议)\n"
            + "- overall_suggestion (总体改进建议)",
            req.title(), req.content().length() > 3000 ? req.content().substring(0, 3000) : req.content());

        ContentHealthAuditEntity entity = new ContentHealthAuditEntity();
        entity.setTenantId(tenantId);
        entity.setTitle(req.title());
        entity.setSourceUrl(req.sourceUrl());
        entity.setArticleId(req.articleId());
        entity.setContent(req.content().length() > 5000 ? req.content().substring(0, 5000) : req.content());
        entity.setStatus("COMPLETED");
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        entity.setDeleted(0);

        try {
            AiChatResponse resp = aiGateway.invoke(tenantId, AiScenario.CONTENT_GENERATION,
                new AiChatRequest(systemPrompt, userPrompt, Map.of()));
            String answer = resp.answer();
            int start = answer.indexOf('{');
            int end = answer.lastIndexOf('}');
            if (start >= 0 && end > start) {
                Map<String, Object> result = objectMapper.readValue(
                    answer.substring(start, end + 1), new TypeReference<>() {});
                entity.setStructureScore(toInt(result.get("structure_score")));
                entity.setAuthorityScore(toInt(result.get("authority_score")));
                entity.setEntityClarityScore(toInt(result.get("entity_clarity_score")));
                entity.setQaMatchScore(toInt(result.get("qa_match_score")));
                entity.setFreshnessScore(toInt(result.get("freshness_score")));
                entity.setStructureSuggestion(toStr(result.get("structure_suggestion")));
                entity.setAuthoritySuggestion(toStr(result.get("authority_suggestion")));
                entity.setEntityClaritySuggestion(toStr(result.get("entity_clarity_suggestion")));
                entity.setQaMatchSuggestion(toStr(result.get("qa_match_suggestion")));
                entity.setFreshnessSuggestion(toStr(result.get("freshness_suggestion")));
                entity.setOverallSuggestion(toStr(result.get("overall_suggestion")));
                int total = entity.getStructureScore() + entity.getAuthorityScore()
                    + entity.getEntityClarityScore() + entity.getQaMatchScore() + entity.getFreshnessScore();
                entity.setTotalScore(total);
            }
        } catch (Exception e) {
            entity.setTotalScore(0);
            entity.setStructureScore(0);
            entity.setAuthorityScore(0);
            entity.setEntityClarityScore(0);
            entity.setQaMatchScore(0);
            entity.setFreshnessScore(0);
            entity.setOverallSuggestion("AI 评分失败，请稍后重试");
            entity.setStatus("FAILED");
        }

        auditMapper.insert(entity);
        return ContentHealthReportResponse.from(entity);
    }

    private int toInt(Object val) {
        if (val instanceof Number n) return n.intValue();
        return 0;
    }

    private String toStr(Object val) {
        return val != null ? val.toString() : "";
    }
}
