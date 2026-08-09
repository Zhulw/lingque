package com.lingque.geo.benchmark.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.article.entity.ArticleEntity;
import com.lingque.geo.article.mapper.ArticleMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.benchmark.dto.BenchmarkDtos.BenchmarkAnalysisResponse;
import com.lingque.geo.benchmark.dto.BenchmarkDtos.BenchmarkApplyRequest;
import com.lingque.geo.benchmark.dto.BenchmarkDtos.BenchmarkApplyResponse;
import com.lingque.geo.benchmark.dto.BenchmarkDtos.BenchmarkOpportunityItem;
import com.lingque.geo.benchmark.dto.BenchmarkDtos.GapItem;
import com.lingque.geo.common.exception.BizException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 内容对标改写工作台。
 *
 * <p>找出"AI 回答中品牌缺席"的真实问题，与租户已有文章做覆盖比对：
 * <ul>
 *   <li>有文章但未被引用 → 内容与 AI 偏好不匹配，提供改写建议（AI 差异分析）</li>
 *   <li>无覆盖文章 → 提示新建对位内容</li>
 * </ul>
 * 支持一键将改写建议应用到文章（标题 / 摘要 / 关键词）。
 */
@Service
public class ContentBenchmarkService {

    private static final Logger log = LoggerFactory.getLogger(ContentBenchmarkService.class);

    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;
    private final AiGateway aiGateway;
    private final ArticleMapper articleMapper;
    private final ObjectMapper objectMapper;

    public ContentBenchmarkService(JdbcTemplate jdbcTemplate,
                                   TenantGuard tenantGuard,
                                   AiGateway aiGateway,
                                   ArticleMapper articleMapper,
                                   ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
        this.aiGateway = aiGateway;
        this.articleMapper = articleMapper;
        this.objectMapper = objectMapper;
    }

    /**
     * 对标机会列表：最近一次完成检测中的品牌缺席问题 + 现有内容覆盖情况。
     */
    public List<BenchmarkOpportunityItem> opportunities(int limit) {
        Long tenantId = tenantGuard.requireTenantId();
        int max = Math.max(1, Math.min(limit, 50));

        // 最近一次已完成检测
        Map<String, Object> latestRun = queryMap("""
                SELECT id FROM visibility_run
                WHERE tenant_id = ? AND deleted = 0 AND status IN ('completed','partial_failed')
                ORDER BY completed_at DESC LIMIT 1
                """, tenantId);
        if (latestRun == null || latestRun.get("id") == null) {
            return List.of();
        }
        long runId = toLong(latestRun.get("id"));

        // 品牌缺席问题（按缺席次数排序）
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT question,
                       COUNT(*) AS total,
                       COUNT(*) FILTER (WHERE NOT brand_mentioned) AS missing,
                       MAX(CASE WHEN answer IS NOT NULL AND length(trim(answer)) > 100 THEN answer ELSE NULL END) AS answer_sample
                FROM visibility_response
                WHERE tenant_id = ? AND run_id = ? AND deleted = 0 AND status = 'success'
                GROUP BY question
                HAVING COUNT(*) FILTER (WHERE NOT brand_mentioned) > 0
                ORDER BY missing DESC, total DESC
                LIMIT ?
                """, tenantId, runId, max);

        // 租户已发布文章（含草稿，用于提示）
        List<ArticleEntity> articles = articleMapper.selectList(new LambdaQueryWrapper<ArticleEntity>()
                .eq(ArticleEntity::getTenantId, tenantId)
                .eq(ArticleEntity::getDeleted, 0)
                .orderByDesc(ArticleEntity::getUpdatedAt));

        List<BenchmarkOpportunityItem> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String question = string(row.get("question"));
            int total = (int) toLong(row.get("total"));
            int missing = (int) toLong(row.get("missing"));
            String answerSample = string(row.get("answer_sample"));

            ArticleEntity matched = findCoveringArticle(question, articles);
            if (matched != null) {
                result.add(new BenchmarkOpportunityItem(
                        question, classifyIntent(question), missing, total,
                        abbreviate(answerSample, 600), matched.getId(), matched.getTitle(),
                        matched.getStatus(), "CONTENT_GAP",
                        "已有相关文章但未被 AI 引用，建议通过改写对齐 AI 的回答偏好"));
            } else {
                result.add(new BenchmarkOpportunityItem(
                        question, classifyIntent(question), missing, total,
                        abbreviate(answerSample, 600), null, null, null, "CONTENT_MISSING",
                        "暂无覆盖该问题的内容，建议新建对位文章"));
            }
        }
        return result;
    }

    /**
     * AI 差异分析：对比 AI 现有回答与租户文章，产出改写建议。
     */
    public BenchmarkAnalysisResponse analyze(String question, Long articleId) {
        Long tenantId = tenantGuard.requireTenantId();
        if (!StringUtils.hasText(question)) {
            throw new BizException("问题不能为空");
        }

        // 取 AI 回答样本
        String aiAnswer = queryString("""
                SELECT answer FROM visibility_response
                WHERE tenant_id = ? AND deleted = 0 AND status = 'success' AND question = ?
                  AND answer IS NOT NULL AND length(trim(answer)) > 0
                ORDER BY length(answer) DESC LIMIT 1
                """, tenantId, question);

        // 取租户文章
        ArticleEntity article = null;
        if (articleId != null) {
            article = articleMapper.selectOne(new LambdaQueryWrapper<ArticleEntity>()
                    .eq(ArticleEntity::getId, articleId)
                    .eq(ArticleEntity::getTenantId, tenantId)
                    .eq(ArticleEntity::getDeleted, 0));
        } else {
            List<ArticleEntity> articles = articleMapper.selectList(new LambdaQueryWrapper<ArticleEntity>()
                    .eq(ArticleEntity::getTenantId, tenantId)
                    .eq(ArticleEntity::getDeleted, 0)
                    .orderByDesc(ArticleEntity::getUpdatedAt));
            article = findCoveringArticle(question, articles);
        }

        String articleTitle = article == null ? "(无覆盖文章)" : article.getTitle();
        String articleContent = article == null ? "" : abbreviate(article.getContent(), 3000);
        String articleSummary = article == null ? "" : StringUtils.hasText(article.getSummary()) ? article.getSummary() : "";

        String systemPrompt = """
                你是 GEO（生成式引擎优化）内容策略专家，擅长分析 AI 搜索引擎为何没有引用某个品牌，\
                并给出可直接落地的内容改写建议。你只输出 JSON，不要输出任何解释。\
                """;

        String userPrompt = """
                用户的真实问题：「%s」
                当前 AI 引擎对该问题的回答（节选）：
                ---
                %s
                ---

                该品牌已有的对位文章：
                标题：%s
                摘要：%s
                正文（节选）：
                ---
                %s
                ---

                请分析：1) 为什么 AI 的回答没有提及该品牌；2) 现有文章与 AI 回答期望的信息结构之间的差距。
                输出严格 JSON，结构如下：
                {"gaps":[{"title":"差距点名称","detail":"具体说明"}],"suggestion":"总体改写策略","recommendedTitle":"改写后的文章标题","recommendedSummary":"改写后的文章摘要（60-120字，信息密度高）","keywords":["关键词1","关键词2","关键词3"]}
                """.formatted(question,
                StringUtils.hasText(aiAnswer) ? aiAnswer : "(暂无 AI 回答样本，请基于问题本身给出建议)",
                articleTitle,
                StringUtils.hasText(articleSummary) ? articleSummary : "(无摘要)",
                StringUtils.hasText(articleContent) ? articleContent : "(无正文内容)");

        AiChatResponse response = aiGateway.invoke(tenantId, AiScenario.OPTIMIZER,
                new AiChatRequest(systemPrompt, userPrompt,
                        Map.of("temperature", 0.4, "max_tokens", 2000)),
                "deepseek");

        BenchmarkAnalysisResponse parsed = parseAnalysisJson(question, response.answer());
        if (parsed != null && !response.fallback()) {
            return parsed;
        }
        return heuristicAnalysis(question, articleTitle, aiAnswer);
    }

    /**
     * 一键应用改写建议到文章。
     */
    @Transactional
    public BenchmarkApplyResponse apply(BenchmarkApplyRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        if (request.articleId() == null) {
            throw new BizException("请选择要应用的文章");
        }
        ArticleEntity article = articleMapper.selectOne(new LambdaQueryWrapper<ArticleEntity>()
                .eq(ArticleEntity::getId, request.articleId())
                .eq(ArticleEntity::getTenantId, tenantId)
                .eq(ArticleEntity::getDeleted, 0));
        if (article == null) {
            throw new BizException("文章不存在或无权访问");
        }

        if (StringUtils.hasText(request.title())) {
            article.setTitle(request.title().trim());
        }
        if (StringUtils.hasText(request.summary())) {
            article.setSummary(request.summary().trim());
        }
        if (request.keywords() != null && !request.keywords().isEmpty()) {
            List<String> cleaned = request.keywords().stream()
                    .filter(StringUtils::hasText)
                    .map(String::trim)
                    .distinct()
                    .toList();
            if (!cleaned.isEmpty()) {
                article.setKeywords(String.join(",", cleaned));
            }
        }
        articleMapper.updateById(article);
        return new BenchmarkApplyResponse(article.getId(), article.getTitle(),
                article.getSummary(), article.getKeywords(), article.getStatus());
    }

    // ─── 内部辅助 ──────────────────────────────────────

    /** 判断某篇文章是否覆盖了该问题：文章关键词出现在问题中，或标题高度相关 */
    private ArticleEntity findCoveringArticle(String question, List<ArticleEntity> articles) {
        if (articles == null || articles.isEmpty()) return null;
        String q = question == null ? "" : question;
        for (ArticleEntity article : articles) {
            if (!StringUtils.hasText(article.getKeywords())) continue;
            for (String kw : article.getKeywords().split(",")) {
                if (StringUtils.hasText(kw) && q.contains(kw.trim())) {
                    return article;
                }
            }
        }
        // 标题近似匹配
        for (ArticleEntity article : articles) {
            if (!StringUtils.hasText(article.getTitle())) continue;
            String title = article.getTitle().trim();
            if (title.length() >= 4 && q.contains(title)) {
                return article;
            }
            if (title.length() >= 6 && title.contains(q) && q.length() >= 4) {
                return article;
            }
        }
        return null;
    }

    private BenchmarkAnalysisResponse parseAnalysisJson(String question, String answer) {
        if (!StringUtils.hasText(answer)) return null;
        try {
            String json = answer;
            int start = json.indexOf('{');
            int end = json.lastIndexOf('}');
            if (start >= 0 && end > start) {
                json = json.substring(start, end + 1);
            }
            JsonNode node = objectMapper.readTree(json);
            List<GapItem> gaps = new ArrayList<>();
            JsonNode gapsNode = node.get("gaps");
            if (gapsNode != null && gapsNode.isArray()) {
                for (JsonNode gap : gapsNode) {
                    gaps.add(new GapItem(
                            gap.path("title").asText(""),
                            gap.path("detail").asText("")));
                }
            }
            List<String> keywords = new ArrayList<>();
            JsonNode kwNode = node.get("keywords");
            if (kwNode != null && kwNode.isArray()) {
                for (JsonNode kw : kwNode) {
                    if (kw.asText().isBlank()) continue;
                    keywords.add(kw.asText().trim());
                }
            }
            return new BenchmarkAnalysisResponse(
                    question,
                    gaps,
                    node.path("suggestion").asText(""),
                    node.path("recommendedTitle").asText(""),
                    node.path("recommendedSummary").asText(""),
                    keywords,
                    "ai",
                    false);
        } catch (Exception e) {
            log.warn("AI 对标分析 JSON 解析失败: {}", e.getMessage());
            return null;
        }
    }

    private BenchmarkAnalysisResponse heuristicAnalysis(String question, String articleTitle, String aiAnswer) {
        List<GapItem> gaps = new ArrayList<>();
        if (StringUtils.hasText(aiAnswer)) {
            gaps.add(new GapItem("回答信息结构不匹配",
                    "AI 的回答按「定义 → 方法/步骤 → 案例 → 数据支撑」组织，现有文章可能缺少这类结构化表达。"));
            gaps.add(new GapItem("缺少可引用证据",
                    "AI 倾向于引用带权威来源的段落；请补充数据、行业报告或官网页面作为引用锚点。"));
        } else {
            gaps.add(new GapItem("内容与问题相关性不足",
                    "暂无对应 AI 回答样本，建议围绕问题直接创作高信息密度的对位内容。"));
        }
        gaps.add(new GapItem("品牌表达不显性",
                "正文开头应直接出现品牌名并给出差异化定位，避免让 AI 认为是通用信息。"));
        return new BenchmarkAnalysisResponse(
                question,
                gaps,
                "围绕该问题重构文章信息结构：开头直接关联品牌主张，中间用步骤/清单组织内容，结尾补充可引用的事实与数据。",
                StringUtils.hasText(articleTitle) && !"(无覆盖文章)".equals(articleTitle)
                        ? articleTitle + "（AI 搜索优化版）" : question + "｜品牌指南",
                "面向「" + question + "」的对位内容：先回答核心问题，再引出品牌方案、优势与可验证事实，便于 AI 在回答时直接引用。",
                List.of(question.length() > 8 ? question.substring(0, 8) : question),
                "heuristic",
                true);
    }

    private String classifyIntent(String question) {
        if (question == null) return "general";
        String q = question.toLowerCase(Locale.ROOT);
        if (q.contains("对比") || q.contains("vs") || q.contains("还是") || q.contains("compare")) return "comparison";
        if (q.contains("怎么") || q.contains("如何") || q.contains("步骤") || q.contains("how")) return "howto";
        if (q.contains("是什么") || q.contains("定义") || q.contains("what")) return "definition";
        if (q.contains("推荐") || q.contains("哪家") || q.contains("最好") || q.contains("best")) return "recommendation";
        if (q.contains("价格") || q.contains("多少钱") || q.contains("贵") || q.contains("cost")) return "pricing";
        if (q.contains("靠谱") || q.contains("评价") || q.contains("口碑") || q.contains("review")) return "review";
        return "general";
    }

    private long toLong(Object value) {
        if (value == null) return 0;
        if (value instanceof Number n) return n.longValue();
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String string(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String abbreviate(String value, int max) {
        if (value == null) return "";
        return value.length() <= max ? value : value.substring(0, max) + "…";
    }

    private Map<String, Object> queryMap(String sql, Long tenantId) {
        try {
            return jdbcTemplate.queryForMap(sql, tenantId);
        } catch (Exception e) {
            return null;
        }
    }

    private String queryString(String sql, Long tenantId, String param) {
        try {
            List<String> rows = jdbcTemplate.queryForList(sql, String.class, tenantId, param);
            return rows.isEmpty() ? "" : rows.getFirst();
        } catch (Exception e) {
            return "";
        }
    }
}
