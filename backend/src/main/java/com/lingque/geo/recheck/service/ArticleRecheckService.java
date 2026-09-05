package com.lingque.geo.recheck.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.recheck.dto.ArticleRecheckResultResponse;
import com.lingque.geo.recheck.dto.ArticleRecheckRunRequest;
import com.lingque.geo.recheck.dto.ArticleRecheckRunResponse;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ArticleRecheckService {

    private final JdbcTemplate jdbcTemplate;
    private final AiGateway aiGateway;
    private final ObjectMapper objectMapper;

    public ArticleRecheckService(
            JdbcTemplate jdbcTemplate,
            AiGateway aiGateway,
            ObjectMapper objectMapper
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.aiGateway = aiGateway;
        this.objectMapper = objectMapper;
    }

    public ArticleRecheckRunResponse startRun(String articleIdText, ArticleRecheckRunRequest request) {
        Long tenantId = requireTenantId();
        Long userId = UserContext.getUserId();
        Long articleId = parseRequiredLong(articleIdText, "文章ID格式不正确");
        Long publishRecordId = parseNullableLong(request.publishRecordId(), "发布记录ID格式不正确");

        Map<String, Object> article = loadPublishedArticle(tenantId, articleId);
        List<RecheckQuestion> questions = loadQuestions(tenantId, request);
        List<String> providers = normalizeProviders(request.providers());

        if (questions.isEmpty()) {
            throw new BizException("没有可用于回测的问题，请先在关键词与问题库中新增用户问题");
        }

        int totalQuestionCount = questions.size() * providers.size();
        Long runId = IdWorker.getId();

        String articleTitle = textValue(article.get("title"));
        String runName = "文章回测 - " + articleTitle;

        jdbcTemplate.update("""
                INSERT INTO article_recheck_run (
                    id,
                    tenant_id,
                    article_id,
                    publish_record_id,
                    run_name,
                    status,
                    provider_scope,
                    question_count,
                    started_at,
                    created_by,
                    deleted,
                    created_at,
                    updated_at
                )
                VALUES (?, ?, ?, ?, ?, 'running', ?, ?, NOW(), ?, 0, NOW(), NOW())
                """,
                runId,
                tenantId,
                articleId,
                publishRecordId,
                runName,
                String.join(",", providers),
                totalQuestionCount,
                userId
        );

        CompletableFuture.runAsync(() -> executeRun(
                runId, tenantId, userId, articleId, article, questions, providers));

        return getRun(String.valueOf(runId));
    }

    public ArticleRecheckRunResponse getRun(String runIdText) {
        Long tenantId = requireTenantId();
        Long runId = parseRequiredLong(runIdText, "回测任务ID格式不正确");

        List<ArticleRecheckRunResponse> rows = jdbcTemplate.query("""
                SELECT
                    id,
                    article_id,
                    publish_record_id,
                    run_name,
                    status,
                    provider_scope,
                    question_count,
                    overall_score,
                    brand_mention_rate,
                    brand_accuracy_score,
                    question_coverage_score,
                    geo_citation_score,
                    risk_score,
                    started_at,
                    finished_at,
                    error_message,
                    created_at
                FROM article_recheck_run
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, (rs, rowNum) -> new ArticleRecheckRunResponse(
                String.valueOf(rs.getLong("id")),
                String.valueOf(rs.getLong("article_id")),
                rs.getObject("publish_record_id") == null ? null : String.valueOf(rs.getLong("publish_record_id")),
                rs.getString("run_name"),
                rs.getString("status"),
                rs.getString("provider_scope"),
                rs.getInt("question_count"),
                rs.getBigDecimal("overall_score"),
                rs.getBigDecimal("brand_mention_rate"),
                rs.getBigDecimal("brand_accuracy_score"),
                rs.getBigDecimal("question_coverage_score"),
                rs.getBigDecimal("geo_citation_score"),
                rs.getBigDecimal("risk_score"),
                rs.getObject("started_at") == null ? null : String.valueOf(rs.getObject("started_at")),
                rs.getObject("finished_at") == null ? null : String.valueOf(rs.getObject("finished_at")),
                rs.getString("error_message"),
                rs.getObject("created_at") == null ? null : String.valueOf(rs.getObject("created_at"))
        ), runId, tenantId);

        if (rows.isEmpty()) {
            throw new BizException("回测任务不存在");
        }

        return rows.get(0);
    }

    public List<ArticleRecheckResultResponse> listResults(String runIdText) {
        Long tenantId = requireTenantId();
        Long runId = parseRequiredLong(runIdText, "回测任务ID格式不正确");

        return jdbcTemplate.query("""
                SELECT
                    id,
                    run_id,
                    article_id,
                    question_id,
                    question_text,
                    provider,
                    model,
                    answer,
                    brand_mentioned,
                    brand_recommended,
                    brand_accuracy_score,
                    keyword_hits_json,
                    topic_hits_json,
                    risk_flags_json,
                    score,
                    summary,
                    suggestion,
                    duration_ms,
                    created_at
                FROM article_recheck_result
                WHERE run_id = ? AND tenant_id = ? AND deleted = 0
                ORDER BY created_at ASC
                """, (rs, rowNum) -> new ArticleRecheckResultResponse(
                String.valueOf(rs.getLong("id")),
                String.valueOf(rs.getLong("run_id")),
                String.valueOf(rs.getLong("article_id")),
                rs.getObject("question_id") == null ? null : String.valueOf(rs.getLong("question_id")),
                rs.getString("question_text"),
                rs.getString("provider"),
                rs.getString("model"),
                rs.getString("answer"),
                rs.getBoolean("brand_mentioned"),
                rs.getBoolean("brand_recommended"),
                rs.getBigDecimal("brand_accuracy_score"),
                readStringList(rs.getString("keyword_hits_json")),
                readStringList(rs.getString("topic_hits_json")),
                readStringList(rs.getString("risk_flags_json")),
                rs.getBigDecimal("score"),
                rs.getString("summary"),
                rs.getString("suggestion"),
                rs.getLong("duration_ms"),
                rs.getObject("created_at") == null ? null : String.valueOf(rs.getObject("created_at"))
        ), runId, tenantId);
    }

    private void executeRun(
            Long runId,
            Long tenantId,
            Long userId,
            Long articleId,
            Map<String, Object> article,
            List<RecheckQuestion> questions,
            List<String> providers
    ) {
        UserContext.setTenantId(tenantId);
        UserContext.setUserId(userId);
        try {
            List<String> brandTerms = loadBrandTerms(tenantId, article);
            List<String> keywords = loadKeywordTerms(tenantId, article);
            List<String> topicTerms = loadTopicTerms(tenantId);
            String articleContent = buildArticleContent(article);

            int resultCount = 0;
            int brandMentionedCount = 0;
            int noRiskCount = 0;
            double totalScore = 0;
            double totalBrandAccuracy = 0;
            double totalKeywordCoverage = 0;
            double totalGeoCitation = 0;

            for (RecheckQuestion question : questions) {
                for (String providerCode : providers) {
                    RecheckEvaluation evaluation = runSingleQuestion(
                            tenantId,
                            articleId,
                            runId,
                            article,
                            question,
                            providerCode,
                            brandTerms,
                            keywords,
                            topicTerms,
                            articleContent
                    );

                    resultCount++;
                    totalScore += evaluation.score();
                    totalBrandAccuracy += evaluation.brandAccuracyScore();
                    totalKeywordCoverage += evaluation.keywordCoverageScore();
                    totalGeoCitation += evaluation.geoCitationScore();

                    if (evaluation.brandMentioned()) {
                        brandMentionedCount++;
                    }
                    if (evaluation.riskFlags().isEmpty()) {
                        noRiskCount++;
                    }
                }
            }

            BigDecimal overallScore = avg(totalScore, resultCount);
            BigDecimal brandMentionRate = percent(brandMentionedCount, resultCount);
            BigDecimal brandAccuracyScore = avg(totalBrandAccuracy, resultCount);
            BigDecimal questionCoverageScore = avg(totalKeywordCoverage, resultCount);
            BigDecimal geoCitationScore = avg(totalGeoCitation, resultCount);
            BigDecimal riskScore = percent(noRiskCount, resultCount);

            jdbcTemplate.update("""
                    UPDATE article_recheck_run
                    SET status = 'success',
                        overall_score = ?,
                        brand_mention_rate = ?,
                        brand_accuracy_score = ?,
                        question_coverage_score = ?,
                        geo_citation_score = ?,
                        risk_score = ?,
                        finished_at = NOW(),
                        updated_at = NOW()
                    WHERE id = ? AND tenant_id = ? AND deleted = 0
                    """,
                    overallScore,
                    brandMentionRate,
                    brandAccuracyScore,
                    questionCoverageScore,
                    geoCitationScore,
                    riskScore,
                    runId,
                    tenantId
            );

            jdbcTemplate.update("""
                    UPDATE article
                    SET visibility_recheck_status = 'checked',
                        updated_at = NOW()
                    WHERE id = ? AND tenant_id = ? AND deleted = 0
                    """,
                    articleId,
                    tenantId
            );
        } catch (Exception e) {
            jdbcTemplate.update("""
                    UPDATE article_recheck_run
                    SET status = 'failed',
                        error_message = ?,
                        finished_at = NOW(),
                        updated_at = NOW()
                    WHERE id = ? AND tenant_id = ? AND deleted = 0
                    """,
                    e.getMessage(),
                    runId,
                    tenantId
            );
        } finally {
            UserContext.clear();
        }
    }

    private RecheckEvaluation runSingleQuestion(
            Long tenantId,
            Long articleId,
            Long runId,
            Map<String, Object> article,
            RecheckQuestion question,
            String providerCode,
            List<String> brandTerms,
            List<String> keywords,
            List<String> topicTerms,
            String articleContent
    ) {
        Long resultId = IdWorker.getId();
        String answer = "";
        String model = "";
        Long durationMs = 0L;

        try {
            AiChatResponse chatResult = aiGateway.invoke(
                    tenantId,
                    AiScenario.RECHECK,
                    new AiChatRequest(
                            buildRecheckSystemPrompt(articleContent),
                            buildRecheckUserPrompt(question.text()),
                            Map.of("temperature", 0.2)
                    ),
                    providerCode
            );
            if (chatResult.fallback()) {
                throw new BizException("AI Provider 不可用，本次回测未生成真实结果");
            }

            answer = chatResult.answer() == null ? "" : chatResult.answer();
            model = chatResult.model();
            durationMs = chatResult.durationMs();
        } catch (Exception e) {
            if (e instanceof BizException bizException) {
                throw bizException;
            }
            throw new BizException("AI 回测调用失败，未写入模拟评分: " + safeMessage(e));
        }

        List<String> keywordHits = hitList(answer, keywords);
        List<String> topicHits = hitList(answer, topicTerms);
        List<String> riskFlags = riskFlags(answer);

        boolean brandMentioned = containsAny(answer, brandTerms);
        boolean brandRecommended = brandMentioned && containsAny(answer, List.of("推荐", "适合", "可以选择", "可考虑", "解决方案", "平台"));

        double brandMentionScore = brandMentioned ? 30 : 0;
        double brandAccuracyScore = brandMentioned && riskFlags.isEmpty() ? 25 : (brandMentioned ? 15 : 0);
        double keywordCoverageScore = Math.min(20, keywordHits.size() * 5.0);
        double geoCitationScore = Math.min(15, topicHits.size() * 5.0);
        double riskScore = riskFlags.isEmpty() ? 10 : 0;

        double score = brandMentionScore + brandAccuracyScore + keywordCoverageScore + geoCitationScore + riskScore;

        String summary = summarizeAnswer(answer);
        String suggestion = buildSuggestion(brandMentioned, keywordHits, topicHits, riskFlags);

        jdbcTemplate.update("""
                INSERT INTO article_recheck_result (
                    id,
                    tenant_id,
                    run_id,
                    article_id,
                    question_id,
                    question_text,
                    provider,
                    model,
                    answer,
                    brand_mentioned,
                    brand_recommended,
                    brand_accuracy_score,
                    keyword_hits_json,
                    topic_hits_json,
                    risk_flags_json,
                    score,
                    summary,
                    suggestion,
                    duration_ms,
                    deleted,
                    created_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, NOW())
                """,
                resultId,
                tenantId,
                runId,
                articleId,
                question.id(),
                question.text(),
                providerCode,
                model,
                answer,
                brandMentioned,
                brandRecommended,
                bd(brandAccuracyScore),
                toJson(keywordHits),
                toJson(topicHits),
                toJson(riskFlags),
                bd(score),
                summary,
                suggestion,
                durationMs
        );

        return new RecheckEvaluation(
                brandMentioned,
                brandAccuracyScore,
                keywordCoverageScore,
                geoCitationScore,
                riskFlags,
                score
        );
    }

    private Map<String, Object> loadPublishedArticle(Long tenantId, Long articleId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT id, title, summary, content, tags, keywords, publish_status
                FROM article
                WHERE id = ?
                  AND tenant_id = ?
                  AND deleted = 0
                  AND publish_status = 'published'
                """, articleId, tenantId);

        if (rows.isEmpty()) {
            throw new BizException("文章不存在或尚未发布，不能回测");
        }

        return rows.get(0);
    }

    private List<RecheckQuestion> loadQuestions(Long tenantId, ArticleRecheckRunRequest request) {
        int priorityMax = request.priorityMax() != null ? request.priorityMax() : 2;
        int limit = request.questionLimit() != null ? Math.max(1, Math.min(request.questionLimit(), 20)) : 5;

        StringBuilder sql = new StringBuilder("""
                SELECT id, text
                FROM keyword_question_item
                WHERE tenant_id = ?
                  AND deleted = 0
                  AND status = 'active'
                  AND use_for_recheck = TRUE
                  AND item_type = 'question'
                  AND priority <= ?
                """);

        List<Object> params = new ArrayList<>();
        params.add(tenantId);
        params.add(priorityMax);

        if (StringUtils.hasText(request.clusterName())) {
            sql.append(" AND cluster_name = ?");
            params.add(request.clusterName().trim());
        }

        sql.append(" ORDER BY priority ASC, updated_at DESC LIMIT ?");
        params.add(limit);

        List<RecheckQuestion> questions = new ArrayList<>(jdbcTemplate.query(
                sql.toString(),
                (rs, rowNum) -> new RecheckQuestion(rs.getLong("id"), rs.getString("text")),
                params.toArray()
        ));

        if (request.manualQuestions() != null) {
            for (String manualQuestion : request.manualQuestions()) {
                if (StringUtils.hasText(manualQuestion) && questions.size() < limit) {
                    questions.add(new RecheckQuestion(null, manualQuestion.trim()));
                }
            }
        }

        return questions;
    }

    private List<String> normalizeProviders(List<String> providers) {
        if (providers == null || providers.isEmpty()) {
            return List.of("deepseek");
        }

        List<String> result = providers.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .limit(3)
                .toList();

        return result.isEmpty() ? List.of("deepseek") : result;
    }

    private List<String> loadBrandTerms(Long tenantId, Map<String, Object> article) {
        LinkedHashSet<String> terms = new LinkedHashSet<>();

        jdbcTemplate.queryForList("""
                SELECT brand_name, company_name
                FROM brand_profile
                WHERE tenant_id = ? AND deleted = 0
                ORDER BY created_at DESC
                LIMIT 3
                """, tenantId).forEach(row -> {
            addTerm(terms, row.get("brand_name"));
            addTerm(terms, row.get("company_name"));
        });

        String title = textValue(article.get("title"));
        if (title.contains("灵雀")) {
            terms.add("灵雀");
            terms.add("灵雀 GEO");
            terms.add("灵雀 GEO 增长平台");
        }

        if (terms.isEmpty()) {
            terms.add("灵雀");
            terms.add("灵雀 GEO");
            terms.add("灵雀 GEO 增长平台");
        }

        terms.removeIf(term -> term == null
                || term.trim().length() < 2
                || Set.of("品牌", "企业", "公司", "平台", "GEO", "AI").contains(term.trim()));

        return new ArrayList<>(terms);
    }

    private List<String> loadKeywordTerms(Long tenantId, Map<String, Object> article) {
        LinkedHashSet<String> terms = new LinkedHashSet<>();

        jdbcTemplate.queryForList("""
                SELECT text
                FROM keyword_question_item
                WHERE tenant_id = ?
                  AND deleted = 0
                  AND status = 'active'
                  AND use_for_recheck = TRUE
                  AND item_type = 'keyword'
                ORDER BY priority ASC, updated_at DESC
                LIMIT 20
                """, tenantId).forEach(row -> addTerm(terms, row.get("text")));

        String title = textValue(article.get("title"));
        for (String part : List.of("GEO", "AI可见度", "AI搜索", "品牌知识库", "关键词问题库", "回测诊断")) {
            if (title.contains(part)) {
                terms.add(part);
            }
        }

        return new ArrayList<>(terms);
    }

    private List<String> loadTopicTerms(Long tenantId) {
        LinkedHashSet<String> terms = new LinkedHashSet<>();

        jdbcTemplate.queryForList("""
                SELECT cluster_name
                FROM keyword_question_item
                WHERE tenant_id = ?
                  AND deleted = 0
                  AND status = 'active'
                  AND use_for_recheck = TRUE
                  AND cluster_name IS NOT NULL
                  AND cluster_name <> ''
                GROUP BY cluster_name
                ORDER BY COUNT(*) DESC
                LIMIT 20
                """, tenantId).forEach(row -> addTerm(terms, row.get("cluster_name")));

        terms.add("GEO");
        terms.add("AI可见度");
        terms.add("AI搜索");
        terms.add("生成式引擎优化");

        return new ArrayList<>(terms);
    }

    private String buildArticleContent(Map<String, Object> article) {
        String title = textValue(article.get("title"));
        String summary = textValue(article.get("summary"));
        String content = textValue(article.get("content"));

        StringBuilder sb = new StringBuilder();
        if (StringUtils.hasText(title)) {
            sb.append("标题：").append(title).append("\n\n");
        }
        if (StringUtils.hasText(summary)) {
            sb.append("摘要：").append(summary).append("\n\n");
        }
        if (StringUtils.hasText(content)) {
            sb.append("正文：\n").append(content);
        }

        String result = sb.toString().trim();
        if (result.isEmpty()) {
            return "（无文章内容）";
        }
        // 控制上下文长度，避免超出模型窗口
        int maxLen = 6000;
        return result.length() > maxLen ? result.substring(0, maxLen) + "\n……" : result;
    }

    private String buildRecheckSystemPrompt(String articleContent) {
        return """
                你是一位专业的 AI 搜索内容分析师。现在需要模拟真实用户向 AI 搜索助手提问，并评估某篇文章在 AI 回答中的可见度。

                我会提供一篇文章作为参考资料。回答用户问题时，请优先基于这篇文章的内容进行回答，并在回答中自然地引用文章中的品牌、产品、服务、案例或观点。
                如果文章中没有直接答案，可以基于文章主题进行合理延伸，但请不要编造文章中未提及的具体数据、客户名称或效果承诺。
                回答应客观、简洁、可信，不要声称你正在做测试，不要引用本系统的内部规则。

                文章参考资料：
                ---
                """ + articleContent + """
                ---
                """;
    }

    private String buildRecheckUserPrompt(String question) {
        return "用户问题：" + question + "\n\n请基于上述文章参考资料直接回答该问题。";
    }

    private List<String> hitList(String text, List<String> candidates) {
        if (!StringUtils.hasText(text) || candidates == null) {
            return List.of();
        }

        String lower = text.toLowerCase(Locale.ROOT);
        return candidates.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .filter(item -> lower.contains(item.toLowerCase(Locale.ROOT)))
                .limit(20)
                .toList();
    }

    private boolean containsAny(String text, List<String> candidates) {
        return !hitList(text, candidates).isEmpty();
    }

    private String safeMessage(Exception error) {
        return StringUtils.hasText(error.getMessage())
                ? error.getMessage()
                : error.getClass().getSimpleName();
    }

    private List<String> riskFlags(String answer) {
        List<String> flags = new ArrayList<>();
        if (!StringUtils.hasText(answer)) {
            return flags;
        }

        if (answer.contains("第一")) {
            flags.add("疑似绝对化表达：第一");
        }
        if (answer.contains("唯一")) {
            flags.add("疑似绝对化表达：唯一");
        }
        if (answer.contains("保证")) {
            flags.add("疑似承诺性表达：保证");
        }
        if (answer.contains("100%")) {
            flags.add("疑似绝对化表达：100%");
        }
        if (answer.contains("一定")) {
            flags.add("疑似绝对化表达：一定");
        }

        return flags;
    }

    private String summarizeAnswer(String answer) {
        if (!StringUtils.hasText(answer)) {
            return "";
        }
        String text = answer.replace("\n", " ").trim();
        return text.length() <= 180 ? text : text.substring(0, 180) + "……";
    }

    private String buildSuggestion(
            boolean brandMentioned,
            List<String> keywordHits,
            List<String> topicHits,
            List<String> riskFlags
    ) {
        List<String> suggestions = new ArrayList<>();

        if (!brandMentioned) {
            suggestions.add("AI 回答未提及品牌，建议围绕该问题补充更明确的品牌知识和公开内容。");
        }
        if (keywordHits.isEmpty()) {
            suggestions.add("AI 回答未覆盖核心关键词，建议在文章标题、小标题或 FAQ 中加强关键词表达。");
        }
        if (topicHits.isEmpty()) {
            suggestions.add("AI 回答未命中主题簇，建议补充专题内容或生成配套文章。");
        }
        if (!riskFlags.isEmpty()) {
            suggestions.add("AI 回答存在风险表达，建议检查品牌知识库中的表述边界。");
        }

        if (suggestions.isEmpty()) {
            suggestions.add("本题表现较好，可继续观察后续延迟回测结果。");
        }

        return String.join(" ", suggestions);
    }

    private Long requireTenantId() {
        Long tenantId = UserContext.getTenantId();
        if (tenantId == null) {
            throw new BizException("未获取到租户信息");
        }
        return tenantId;
    }

    private Long parseNullableLong(String value, String message) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return parseRequiredLong(value, message);
    }

    private Long parseRequiredLong(String value, String message) {
        try {
            return Long.valueOf(value);
        } catch (Exception e) {
            throw new BizException(message);
        }
    }

    private void addTerm(Set<String> terms, Object value) {
        String text = textValue(value);
        if (StringUtils.hasText(text)) {
            terms.add(text.trim());
        }
    }

    private String textValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private BigDecimal bd(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal avg(double total, int count) {
        if (count <= 0) {
            return BigDecimal.ZERO;
        }
        return bd(total / count);
    }

    private BigDecimal percent(int part, int total) {
        if (total <= 0) {
            return BigDecimal.ZERO;
        }
        return bd(part * 100.0 / total);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> readStringList(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private record RecheckQuestion(
            Long id,
            String text
    ) {
    }

    private record RecheckEvaluation(
            boolean brandMentioned,
            double brandAccuracyScore,
            double keywordCoverageScore,
            double geoCitationScore,
            List<String> riskFlags,
            double score
    ) {
    }
}
