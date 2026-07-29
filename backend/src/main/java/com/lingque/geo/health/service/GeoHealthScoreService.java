package com.lingque.geo.health.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.health.entity.GeoHealthScoreEntity;
import com.lingque.geo.health.mapper.GeoHealthScoreMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class GeoHealthScoreService {

    private static final Logger log = LoggerFactory.getLogger(GeoHealthScoreService.class);

    private final GeoHealthScoreMapper scoreMapper;
    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;

    public GeoHealthScoreService(GeoHealthScoreMapper scoreMapper, JdbcTemplate jdbcTemplate, TenantGuard tenantGuard) {
        this.scoreMapper = scoreMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
    }

    @Transactional
    public GeoHealthScoreResponse evaluate() {
        Long tenantId = tenantGuard.requireTenantId();
        
        Map<String, Object> knowledgeMetrics = evaluateKnowledgeCompleteness(tenantId);
        Map<String, Object> contentMetrics = evaluateContentAiFriendly(tenantId);
        Map<String, Object> schemaMetrics = evaluateSchemaCoverage(tenantId);
        Map<String, Object> visibilityMetrics = evaluateAiEngineVisibility(tenantId);

        int knowledgeScore = (int) knowledgeMetrics.get("score");
        int contentScore = (int) contentMetrics.get("score");
        int schemaScore = (int) schemaMetrics.get("score");
        int visibilityScore = (int) visibilityMetrics.get("score");

        int totalScore = (knowledgeScore * 25 + contentScore * 30 + schemaScore * 20 + visibilityScore * 25) / 100;
        
        String note = buildEvaluationNote(knowledgeScore, contentScore, schemaScore, visibilityScore);

        GeoHealthScoreEntity entity = new GeoHealthScoreEntity();
        entity.setTenantId(tenantId);
        entity.setTotalScore(totalScore);
        entity.setKnowledgeCompletenessScore(knowledgeScore);
        entity.setContentAiFriendlyScore(contentScore);
        entity.setSchemaCoverageScore(schemaScore);
        entity.setAiEngineVisibilityScore(visibilityScore);
        entity.setKnowledgeItemCount((Integer) knowledgeMetrics.get("itemCount"));
        entity.setKnowledgeCompletenessRate((BigDecimal) knowledgeMetrics.get("completenessRate"));
        entity.setContentHealthAvgScore((Integer) contentMetrics.get("avgScore"));
        entity.setContentArticleCount((Integer) contentMetrics.get("articleCount"));
        entity.setSchemaTaggedCount((Integer) schemaMetrics.get("taggedCount"));
        entity.setSchemaTotalCount((Integer) schemaMetrics.get("totalCount"));
        entity.setSchemaCoverageRate((BigDecimal) schemaMetrics.get("coverageRate"));
        entity.setAiEngineCount((Integer) visibilityMetrics.get("engineCount"));
        entity.setAiVisibilityRate((BigDecimal) visibilityMetrics.get("visibilityRate"));
        entity.setEvaluationNote(note);
        entity.setCreatedAt(Timestamp.valueOf(LocalDateTime.now()));
        entity.setUpdatedAt(Timestamp.valueOf(LocalDateTime.now()));
        entity.setDeleted(0);

        scoreMapper.insert(entity);

        return new GeoHealthScoreResponse(
                totalScore,
                knowledgeScore,
                contentScore,
                schemaScore,
                visibilityScore,
                note,
                new KnowledgeDimension(
                        (Integer) knowledgeMetrics.get("itemCount"),
                        (BigDecimal) knowledgeMetrics.get("completenessRate")
                ),
                new ContentDimension(
                        (Integer) contentMetrics.get("articleCount"),
                        (Integer) contentMetrics.get("avgScore")
                ),
                new SchemaDimension(
                        (Integer) schemaMetrics.get("taggedCount"),
                        (Integer) schemaMetrics.get("totalCount"),
                        (BigDecimal) schemaMetrics.get("coverageRate")
                ),
                new VisibilityDimension(
                        (Integer) visibilityMetrics.get("engineCount"),
                        (BigDecimal) visibilityMetrics.get("visibilityRate")
                ),
                entity.getCreatedAt()
        );
    }

    public GeoHealthScoreResponse getLatestScore() {
        Long tenantId = tenantGuard.requireTenantId();
        
        GeoHealthScoreEntity entity = scoreMapper.selectOne(
                new LambdaQueryWrapper<GeoHealthScoreEntity>()
                        .eq(GeoHealthScoreEntity::getTenantId, tenantId)
                        .eq(GeoHealthScoreEntity::getDeleted, 0)
                        .orderByDesc(GeoHealthScoreEntity::getCreatedAt)
                        .last("LIMIT 1")
        );

        if (entity == null) {
            return evaluate();
        }

        return new GeoHealthScoreResponse(
                entity.getTotalScore(),
                entity.getKnowledgeCompletenessScore(),
                entity.getContentAiFriendlyScore(),
                entity.getSchemaCoverageScore(),
                entity.getAiEngineVisibilityScore(),
                entity.getEvaluationNote(),
                new KnowledgeDimension(
                        entity.getKnowledgeItemCount(),
                        entity.getKnowledgeCompletenessRate()
                ),
                new ContentDimension(
                        entity.getContentArticleCount(),
                        entity.getContentHealthAvgScore()
                ),
                new SchemaDimension(
                        entity.getSchemaTaggedCount(),
                        entity.getSchemaTotalCount(),
                        entity.getSchemaCoverageRate()
                ),
                new VisibilityDimension(
                        entity.getAiEngineCount(),
                        entity.getAiVisibilityRate()
                ),
                entity.getCreatedAt()
        );
    }

    public List<ScoreHistoryResponse> getScoreHistory(int days) {
        Long tenantId = tenantGuard.requireTenantId();
        
        List<GeoHealthScoreEntity> entities = scoreMapper.selectList(
                new LambdaQueryWrapper<GeoHealthScoreEntity>()
                        .eq(GeoHealthScoreEntity::getTenantId, tenantId)
                        .eq(GeoHealthScoreEntity::getDeleted, 0)
                        .orderByDesc(GeoHealthScoreEntity::getCreatedAt)
        );

        List<ScoreHistoryResponse> history = new ArrayList<>();
        for (GeoHealthScoreEntity entity : entities) {
            history.add(new ScoreHistoryResponse(
                    entity.getTotalScore(),
                    entity.getKnowledgeCompletenessScore(),
                    entity.getContentAiFriendlyScore(),
                    entity.getSchemaCoverageScore(),
                    entity.getAiEngineVisibilityScore(),
                    entity.getCreatedAt()
            ));
        }

        return history;
    }

    private Map<String, Object> evaluateKnowledgeCompleteness(Long tenantId) {
        Map<String, Object> result = new LinkedHashMap<>();
        
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT category, COUNT(*) AS count FROM brand_knowledge_item WHERE tenant_id = ? AND deleted = 0 AND status = 'active' GROUP BY category",
                    tenantId
            );

            Map<String, Long> counts = new LinkedHashMap<>();
            for (Map<String, Object> row : rows) {
                counts.put(String.valueOf(row.get("category")), ((Number) row.get("count")).longValue());
            }

            long company = counts.getOrDefault("company", 0L);
            long product = counts.getOrDefault("product", 0L);
            long cases = counts.getOrDefault("case", 0L);
            long proof = counts.getOrDefault("proof", 0L);
            long faq = counts.getOrDefault("faq", 0L);
            long term = counts.getOrDefault("term", 0L);
            long total = company + product + cases + proof + faq + term;

            int completeness = 0;
            if (company > 0) completeness += 20;
            if (product > 0) completeness += 20;
            if (proof > 0) completeness += 20;
            if (cases > 0) completeness += 15;
            if (faq > 0) completeness += 15;
            if (term > 0) completeness += 10;

            int score = Math.min(completeness, 100);
            
            result.put("itemCount", (int) total);
            result.put("completenessRate", BigDecimal.valueOf(completeness));
            result.put("score", score);
        } catch (Exception e) {
            log.warn("评估知识库完整度失败", e);
            result.put("itemCount", 0);
            result.put("completenessRate", BigDecimal.ZERO);
            result.put("score", 0);
        }

        return result;
    }

    private Map<String, Object> evaluateContentAiFriendly(Long tenantId) {
        Map<String, Object> result = new LinkedHashMap<>();
        
        try {
            Integer articleCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM article WHERE tenant_id = ? AND deleted = 0",
                    Integer.class, tenantId
            );

            if (articleCount == null || articleCount == 0) {
                result.put("articleCount", 0);
                result.put("avgScore", 0);
                result.put("score", 0);
                return result;
            }

            BigDecimal avgScore = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(AVG(total_score), 0) FROM content_health_audit WHERE tenant_id = ? AND deleted = 0 AND total_score IS NOT NULL",
                    BigDecimal.class, tenantId
            );

            int avgScoreInt = avgScore != null ? avgScore.intValue() : 0;
            int score = Math.min(avgScoreInt, 100);

            result.put("articleCount", articleCount);
            result.put("avgScore", avgScoreInt);
            result.put("score", score);
        } catch (Exception e) {
            log.warn("评估内容AI友好度失败", e);
            result.put("articleCount", 0);
            result.put("avgScore", 0);
            result.put("score", 0);
        }

        return result;
    }

    private Map<String, Object> evaluateSchemaCoverage(Long tenantId) {
        Map<String, Object> result = new LinkedHashMap<>();
        
        try {
            Integer totalCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM article WHERE tenant_id = ? AND deleted = 0",
                    Integer.class, tenantId
            );

            if (totalCount == null || totalCount == 0) {
                result.put("taggedCount", 0);
                result.put("totalCount", 0);
                result.put("coverageRate", BigDecimal.ZERO);
                result.put("score", 0);
                return result;
            }

            Integer taggedCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM article WHERE tenant_id = ? AND deleted = 0 AND schema_json_ld IS NOT NULL AND schema_json_ld != ''",
                    Integer.class, tenantId
            );

            taggedCount = taggedCount != null ? taggedCount : 0;
            BigDecimal coverageRate = BigDecimal.ZERO;
            if (totalCount > 0) {
                coverageRate = BigDecimal.valueOf(taggedCount)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(totalCount), 2, java.math.RoundingMode.HALF_UP);
            }

            int score = coverageRate.intValue();

            result.put("taggedCount", taggedCount);
            result.put("totalCount", totalCount);
            result.put("coverageRate", coverageRate);
            result.put("score", score);
        } catch (Exception e) {
            log.warn("评估Schema覆盖率失败", e);
            result.put("taggedCount", 0);
            result.put("totalCount", 0);
            result.put("coverageRate", BigDecimal.ZERO);
            result.put("score", 0);
        }

        return result;
    }

    private Map<String, Object> evaluateAiEngineVisibility(Long tenantId) {
        Map<String, Object> result = new LinkedHashMap<>();
        
        try {
            List<Map<String, Object>> runs = jdbcTemplate.queryForList("""
                    SELECT id, brand_mention_rate
                    FROM visibility_run
                    WHERE tenant_id = ?
                      AND deleted = 0
                      AND status IN ('completed', 'partial_failed')
                    ORDER BY created_at DESC
                    LIMIT 1
                    """, tenantId);

            BigDecimal visibilityRate = BigDecimal.ZERO;
            long engineCount = 0L;
            if (!runs.isEmpty()) {
                Map<String, Object> latestRun = runs.get(0);
                Object rateValue = latestRun.get("brand_mention_rate");
                BigDecimal ratio = rateValue instanceof BigDecimal value
                        ? value
                        : BigDecimal.ZERO;
                visibilityRate = ratio.multiply(BigDecimal.valueOf(100))
                        .setScale(2, java.math.RoundingMode.HALF_UP);

                Object runId = latestRun.get("id");
                Long count = jdbcTemplate.queryForObject("""
                        SELECT COUNT(DISTINCT provider)
                        FROM visibility_response
                        WHERE tenant_id = ?
                          AND run_id = ?
                          AND deleted = 0
                          AND status = 'success'
                        """, Long.class, tenantId, runId);
                engineCount = count == null ? 0L : count;
            }

            int score = visibilityRate.intValue();

            result.put("engineCount", Math.toIntExact(engineCount));
            result.put("visibilityRate", visibilityRate);
            result.put("score", score);
        } catch (Exception e) {
            log.warn("评估AI引擎可见度失败", e);
            result.put("engineCount", 0);
            result.put("visibilityRate", BigDecimal.ZERO);
            result.put("score", 0);
        }

        return result;
    }

    private String buildEvaluationNote(int knowledge, int content, int schema, int visibility) {
        List<String> notes = new ArrayList<>();
        
        if (knowledge >= 80) notes.add("品牌知识库完整度优秀");
        else if (knowledge >= 60) notes.add("品牌知识库较完整，建议补充更多类别");
        else notes.add("品牌知识库需要加强，建议补充企业、产品、案例、资质等类别");

        if (content >= 80) notes.add("内容AI友好度优秀");
        else if (content >= 60) notes.add("内容质量良好，建议继续优化");
        else notes.add("内容质量需要提升，建议使用内容健康审计功能");

        if (schema >= 80) notes.add("Schema标记覆盖率高");
        else if (schema >= 50) notes.add("Schema标记有一定覆盖，建议为更多文章添加标记");
        else notes.add("Schema标记覆盖率低，建议为文章添加结构化数据标记");

        if (visibility >= 80) notes.add("AI引擎可见度优秀");
        else if (visibility >= 50) notes.add("在部分AI引擎中有可见度，建议扩展检测范围");
        else notes.add("AI引擎可见度较低，建议增加监控频率和内容发布");

        return String.join("；", notes);
    }

    public record GeoHealthScoreResponse(
            int totalScore,
            int knowledgeScore,
            int contentScore,
            int schemaScore,
            int visibilityScore,
            String evaluationNote,
            KnowledgeDimension knowledge,
            ContentDimension content,
            SchemaDimension schema,
            VisibilityDimension visibility,
            java.sql.Timestamp createdAt
    ) {}

    public record KnowledgeDimension(int itemCount, BigDecimal completenessRate) {}
    public record ContentDimension(int articleCount, int avgScore) {}
    public record SchemaDimension(int taggedCount, int totalCount, BigDecimal coverageRate) {}
    public record VisibilityDimension(int engineCount, BigDecimal visibilityRate) {}
    public record ScoreHistoryResponse(
            int totalScore,
            int knowledgeScore,
            int contentScore,
            int schemaScore,
            int visibilityScore,
            java.sql.Timestamp createdAt
    ) {}
}
