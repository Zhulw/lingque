package com.lingque.geo.growth.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.ActionItem;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.AttributionPlatform;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.AttributionSummary;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CitationDomain;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CitationIntelligence;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.ClaimRisk;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CommandCenterResponse;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.OnboardingProgress;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.OnboardingStep;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.PromptOpportunity;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.TechnicalAuditSummary;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.TrustSummary;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class GrowthIntelligenceService {

    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;
    private final ObjectMapper objectMapper;

    public GrowthIntelligenceService(JdbcTemplate jdbcTemplate, TenantGuard tenantGuard, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
        this.objectMapper = objectMapper;
    }

    public CommandCenterResponse commandCenter(int requestedDays) {
        Long tenantId = tenantGuard.requireTenantId();
        int days = Math.max(7, Math.min(requestedDays, 365));
        OnboardingProgress onboarding = buildOnboarding(tenantId);
        TrustSummary trust = buildTrust(tenantId);
        List<PromptOpportunity> opportunities = promptOpportunities(tenantId, days, 12);
        CitationIntelligence citations = citationIntelligence(tenantId, days, 10);
        AttributionSummary attribution = attribution(tenantId, days);
        TechnicalAuditSummary latestAudit = latestTechnicalAudit(tenantId);
        List<ActionItem> actions = buildActions(onboarding, trust, opportunities, citations, attribution, latestAudit);
        return new CommandCenterResponse(onboarding, trust, actions, opportunities, citations,
                attribution, latestAudit, LocalDateTime.now());
    }

    public List<PromptOpportunity> promptOpportunities(int requestedDays, int requestedLimit) {
        Long tenantId = tenantGuard.requireTenantId();
        return promptOpportunities(tenantId, Math.max(7, Math.min(requestedDays, 365)),
                Math.max(1, Math.min(requestedLimit, 100)));
    }

    public CitationIntelligence citationIntelligence(int requestedDays, int requestedLimit) {
        Long tenantId = tenantGuard.requireTenantId();
        return citationIntelligence(tenantId, Math.max(7, Math.min(requestedDays, 365)),
                Math.max(1, Math.min(requestedLimit, 100)));
    }

    public TrustSummary trust() {
        return buildTrust(tenantGuard.requireTenantId());
    }

    private OnboardingProgress buildOnboarding(Long tenantId) {
        List<OnboardingStep> steps = new ArrayList<>();
        steps.add(step("brand", "完善品牌档案", "补充品牌、官网、行业和目标客户",
                count("SELECT COUNT(*) FROM brand_profile WHERE tenant_id = ? AND deleted = 0", tenantId) > 0,
                "/workspace/brand?section=profile"));
        steps.add(step("knowledge", "建立事实知识库", "导入企业、产品、案例和 FAQ",
                count("SELECT COUNT(*) FROM brand_knowledge_item WHERE tenant_id = ? AND deleted = 0", tenantId) >= 5,
                "/workspace/brand?section=knowledge"));
        steps.add(step("prompts", "准备用户问题", "至少准备 5 个真实购买与比较问题",
                count("SELECT COUNT(*) FROM visibility_prompt WHERE tenant_id = ? AND deleted = 0 AND is_enabled = TRUE", tenantId) >= 5,
                "/workspace/keywords"));
        steps.add(step("providers", "连接 AI 平台", "至少启用一个已验证的 AI 平台",
                count("SELECT COUNT(*) FROM visibility_provider_config WHERE tenant_id = ? AND deleted = 0 AND enabled = TRUE", tenantId) > 0,
                "/workspace/settings?section=ai"));
        steps.add(step("baseline", "完成基准诊断", "运行第一轮多平台可见度检测",
                count("SELECT COUNT(*) FROM visibility_run WHERE tenant_id = ? AND deleted = 0 AND status IN ('completed','partial_failed')", tenantId) > 0,
                "/workspace/monitoring/runs"));
        steps.add(step("site", "登记目标页面", "登记官网和关键转化页面",
                count("SELECT COUNT(*) FROM site_page WHERE tenant_id = ? AND deleted = 0 AND is_active = TRUE", tenantId) > 0,
                "/workspace/bot-traffic"));
        steps.add(step("audit", "完成技术 GEO 审计", "检查抓取、Schema 和 AI 可读结构",
                count("SELECT COUNT(*) FROM geo_technical_audit WHERE tenant_id = ?", tenantId) > 0,
                "/workspace/growth-center"));

        int completed = (int) steps.stream().filter(OnboardingStep::completed).count();
        int percent = steps.isEmpty() ? 0 : (int) Math.round(completed * 100.0 / steps.size());
        OnboardingStep next = steps.stream().filter(item -> !item.completed()).findFirst().orElse(null);
        return new OnboardingProgress(percent, completed, steps.size(), steps,
                next == null ? "持续监测并执行增长建议" : next.label(),
                next == null ? "/workspace/growth-center" : next.actionUrl());
    }

    private TrustSummary buildTrust(Long tenantId) {
        List<Map<String, Object>> runs = jdbcTemplate.queryForList("""
                SELECT id, name, status, total_jobs, completed_jobs, failed_jobs, completed_at, created_at
                FROM visibility_run
                WHERE tenant_id = ? AND deleted = 0
                ORDER BY created_at DESC
                LIMIT 1
                """, tenantId);
        if (runs.isEmpty()) {
            return new TrustSummary(null, null, "not_started", 0, 0, 0, 0,
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                    "not_available", "v1.0", methodologyNotes(), null);
        }

        Map<String, Object> run = runs.getFirst();
        Long runId = toLongObject(run.get("id"));
        Map<String, Object> evidence = jdbcTemplate.queryForMap("""
                SELECT COUNT(*) AS answer_count,
                       COUNT(*) FILTER (WHERE status = 'success') AS successful,
                       COUNT(*) FILTER (WHERE status <> 'success') AS failed,
                       COUNT(*) FILTER (
                           WHERE status = 'success' AND answer IS NOT NULL AND length(trim(answer)) > 0
                             AND (raw_json IS NOT NULL OR EXISTS (
                                 SELECT 1 FROM visibility_source s
                                 WHERE s.response_id = visibility_response.id AND s.deleted = 0
                             ))
                       ) AS evidence_answers
                FROM visibility_response
                WHERE tenant_id = ? AND run_id = ? AND deleted = 0
                """, tenantId, runId);
        List<Map<String, Object>> agreementRows = jdbcTemplate.queryForList("""
                SELECT question,
                       MIN(CASE WHEN brand_mentioned THEN 1 ELSE 0 END) AS min_mentioned,
                       MAX(CASE WHEN brand_mentioned THEN 1 ELSE 0 END) AS max_mentioned
                FROM visibility_response
                WHERE tenant_id = ? AND run_id = ? AND deleted = 0 AND status = 'success'
                GROUP BY question
                """, tenantId, runId);
        long answerCount = toLong(evidence.get("answer_count"));
        long successful = toLong(evidence.get("successful"));
        long failed = Math.max(toLong(evidence.get("failed")), toLong(run.get("failed_jobs")));
        long evidenceAnswers = toLong(evidence.get("evidence_answers"));
        long agreed = agreementRows.stream()
                .filter(row -> toLong(row.get("min_mentioned")) == toLong(row.get("max_mentioned")))
                .count();
        BigDecimal successRate = percent(successful, Math.max(successful + failed, toLong(run.get("total_jobs"))));
        BigDecimal evidenceCompleteness = percent(evidenceAnswers, Math.max(1, successful));
        BigDecimal agreement = percent(agreed, agreementRows.size());
        BigDecimal confidence = successRate.multiply(new BigDecimal("0.35"))
                .add(evidenceCompleteness.multiply(new BigDecimal("0.35")))
                .add(agreement.multiply(new BigDecimal("0.30")))
                .setScale(2, RoundingMode.HALF_UP);
        String confidenceLevel = confidence.compareTo(new BigDecimal("85")) >= 0 ? "high"
                : confidence.compareTo(new BigDecimal("65")) >= 0 ? "medium" : "low";
        jdbcTemplate.update("""
                UPDATE visibility_run
                SET methodology_version = 'v1.0', confidence_score = ?, evidence_completeness_rate = ?
                WHERE id = ? AND tenant_id = ?
                """, confidence, evidenceCompleteness.divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP), runId, tenantId);
        return new TrustSummary(runId, string(run.get("name")), string(run.get("status")),
                (int) answerCount, (int) successful, (int) failed, (int) evidenceAnswers,
                successRate, evidenceCompleteness, agreement, confidence, confidenceLevel,
                "v1.0", methodologyNotes(), toDateTime(run.get("completed_at"), run.get("created_at")));
    }

    private List<PromptOpportunity> promptOpportunities(Long tenantId, int days, int limit) {
        Timestamp since = Timestamp.valueOf(LocalDateTime.now().minusDays(days));
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                WITH response_stats AS (
                    SELECT r.id, r.question, r.brand_mentioned, r.visibility_score,
                           EXISTS (
                               SELECT 1 FROM visibility_competitor_mention cm
                               WHERE cm.response_id = r.id AND cm.deleted = 0
                           ) AS has_competitor
                    FROM visibility_response r
                    WHERE r.tenant_id = ? AND r.deleted = 0 AND r.status = 'success' AND r.created_at >= ?
                )
                SELECT question,
                       COUNT(*) AS answer_count,
                       COUNT(*) FILTER (WHERE NOT brand_mentioned) AS missing_count,
                       COUNT(*) FILTER (WHERE has_competitor) AS competitor_count,
                       AVG(COALESCE(visibility_score, 0)) AS avg_score
                FROM response_stats
                GROUP BY question
                ORDER BY (COUNT(*) FILTER (WHERE NOT brand_mentioned)) DESC,
                         (COUNT(*) FILTER (WHERE has_competitor)) DESC,
                         AVG(COALESCE(visibility_score, 0)) ASC
                LIMIT ?
                """, tenantId, since, limit);
        List<PromptOpportunity> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String question = string(row.get("question"));
            int answers = (int) toLong(row.get("answer_count"));
            int missing = (int) toLong(row.get("missing_count"));
            int competitors = (int) toLong(row.get("competitor_count"));
            BigDecimal missingRate = percent(missing, answers);
            BigDecimal averageScore = decimal(row.get("avg_score"));
            BigDecimal opportunity = missingRate.multiply(new BigDecimal("0.60"))
                    .add(percent(competitors, answers).multiply(new BigDecimal("0.25")))
                    .add(new BigDecimal("100").subtract(averageScore.min(new BigDecimal("100")))
                            .multiply(new BigDecimal("0.15")))
                    .setScale(2, RoundingMode.HALF_UP);
            result.add(new PromptOpportunity(question, classifyIntent(question), answers, missing, competitors,
                    missingRate, averageScore.setScale(2, RoundingMode.HALF_UP), opportunity,
                    recommendedPromptAction(missingRate, competitors)));
        }
        return result;
    }

    private CitationIntelligence citationIntelligence(Long tenantId, int days, int limit) {
        Timestamp since = Timestamp.valueOf(LocalDateTime.now().minusDays(days));
        Map<String, Object> totals = jdbcTemplate.queryForMap("""
                SELECT COUNT(*) AS total,
                       COUNT(*) FILTER (WHERE is_owned) AS owned,
                       COUNT(DISTINCT domain) FILTER (WHERE NOT is_owned AND domain IS NOT NULL) AS external_domains
                FROM visibility_source
                WHERE tenant_id = ? AND deleted = 0 AND created_at >= ?
                """, tenantId, since);
        int total = (int) toLong(totals.get("total"));
        int owned = (int) toLong(totals.get("owned"));
        int externalDomains = (int) toLong(totals.get("external_domains"));
        List<Map<String, Object>> domains = jdbcTemplate.queryForList("""
                SELECT domain, COUNT(*) AS citation_count, COUNT(DISTINCT response_id) AS answer_count,
                       BOOL_OR(is_owned) AS owned
                FROM visibility_source
                WHERE tenant_id = ? AND deleted = 0 AND created_at >= ? AND domain IS NOT NULL
                GROUP BY domain
                ORDER BY citation_count DESC, answer_count DESC
                LIMIT ?
                """, tenantId, since, limit);
        List<CitationDomain> influential = domains.stream().map(row -> {
            int citationCount = (int) toLong(row.get("citation_count"));
            boolean isOwned = Boolean.TRUE.equals(row.get("owned"));
            return new CitationDomain(string(row.get("domain")), citationCount,
                    (int) toLong(row.get("answer_count")), isOwned,
                    percent(citationCount, Math.max(1, total)),
                    isOwned ? "继续强化该页面的事实、Schema 与更新频率" : "评估该来源的选题与证据结构，并制定引用合作或内容补位计划");
        }).toList();

        List<Map<String, Object>> riskRows = jdbcTemplate.queryForList("""
                SELECT r.id, r.run_id, r.question, r.provider, r.summary
                FROM visibility_response r
                WHERE r.tenant_id = ? AND r.deleted = 0 AND r.status = 'success'
                  AND r.brand_mentioned = TRUE AND r.created_at >= ?
                  AND NOT EXISTS (
                      SELECT 1 FROM visibility_source s
                      WHERE s.response_id = r.id AND s.deleted = 0 AND s.is_owned = TRUE
                  )
                ORDER BY r.created_at DESC
                LIMIT ?
                """, tenantId, since, limit);
        List<ClaimRisk> risks = riskRows.stream().map(row -> new ClaimRisk(
                toLongObject(row.get("id")), string(row.get("question")), string(row.get("provider")),
                string(row.get("summary")), "unsupported_brand_claim",
                "回答提及了品牌，但没有引用品牌自有的权威事实页面，建议人工核验表述和来源",
                "/workspace/monitoring/runs/" + row.get("run_id")
        )).toList();
        return new CitationIntelligence(total, owned, externalDomains, percent(owned, total), influential, risks);
    }

    private AttributionSummary attribution(Long tenantId, int days) {
        Timestamp since = Timestamp.valueOf(LocalDateTime.now().minusDays(days));
        Map<String, Object> totals = jdbcTemplate.queryForMap("""
                SELECT COUNT(DISTINCT session_id) FILTER (WHERE is_ai) AS ai_sessions,
                       COUNT(*) FILTER (WHERE event_type = 'pageview') AS pageviews,
                       COUNT(*) FILTER (WHERE event_type = 'conversion') AS conversions,
                       COALESCE(SUM(event_value) FILTER (WHERE event_type = 'conversion'), 0) AS revenue
                FROM ai_referral_event
                WHERE tenant_id = ? AND created_at >= ?
                """, tenantId, since);
        long sessions = toLong(totals.get("ai_sessions"));
        long pageviews = toLong(totals.get("pageviews"));
        long conversions = toLong(totals.get("conversions"));
        BigDecimal revenue = decimal(totals.get("revenue"));
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT platform_code, COUNT(DISTINCT session_id) AS sessions,
                       COUNT(*) FILTER (WHERE event_type = 'conversion') AS conversions,
                       COALESCE(SUM(event_value) FILTER (WHERE event_type = 'conversion'), 0) AS revenue
                FROM ai_referral_event
                WHERE tenant_id = ? AND created_at >= ? AND is_ai = TRUE
                GROUP BY platform_code
                ORDER BY sessions DESC
                """, tenantId, since);
        List<AttributionPlatform> platforms = rows.stream().map(row -> {
            long platformSessions = toLong(row.get("sessions"));
            long platformConversions = toLong(row.get("conversions"));
            return new AttributionPlatform(string(row.get("platform_code")), platformSessions, platformConversions,
                    decimal(row.get("revenue")), percent(platformConversions, platformSessions));
        }).toList();
        boolean referralReady = count("SELECT COUNT(*) FROM ai_referral_event WHERE tenant_id = ?", tenantId) > 0;
        boolean botReady = count("SELECT COUNT(*) FROM bot_traffic_event WHERE tenant_id = ?", tenantId) > 0;
        List<String> recommendations = new ArrayList<>();
        if (!referralReady) recommendations.add("安装 AI Referral Beacon 或从分析平台导入 AI 来源会话");
        if (!botReady) recommendations.add("配置 CDN/站点 Bot Beacon，识别训练、索引与检索型访问");
        if (referralReady && conversions == 0) recommendations.add("上报注册、咨询、购买等 conversion 事件及金额");
        if (referralReady && revenue.signum() == 0) recommendations.add("为成交事件补充 eventValue，建立 AI 渠道收入归因");
        return new AttributionSummary(days, sessions, pageviews, conversions, revenue,
                percent(conversions, sessions), referralReady, botReady, platforms, recommendations);
    }

    private TechnicalAuditSummary latestTechnicalAudit(Long tenantId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT id, url, score, level, created_at
                FROM geo_technical_audit
                WHERE tenant_id = ?
                ORDER BY created_at DESC
                LIMIT 1
                """, tenantId);
        if (rows.isEmpty()) return null;
        Map<String, Object> row = rows.getFirst();
        return new TechnicalAuditSummary(toLongObject(row.get("id")), string(row.get("url")),
                (int) toLong(row.get("score")), string(row.get("level")), toDateTime(row.get("created_at")));
    }

    private List<ActionItem> buildActions(
            OnboardingProgress onboarding,
            TrustSummary trust,
            List<PromptOpportunity> opportunities,
            CitationIntelligence citations,
            AttributionSummary attribution,
            TechnicalAuditSummary latestAudit
    ) {
        List<ActionItem> actions = new ArrayList<>();
        if (onboarding.percent() < 100) {
            actions.add(action("complete-onboarding", "onboarding", "high", onboarding.nextAction(),
                    "首次配置完成度为 " + onboarding.percent() + "%", "缩短获得第一份可信报告的时间",
                    "继续配置", onboarding.nextActionUrl(), new BigDecimal("95")));
        }
        if (trust.runId() == null) {
            actions.add(action("baseline-run", "measurement", "high", "启动第一轮基准诊断",
                    "当前还没有可用于决策的监测证据", "建立品牌在各 AI 平台的初始基线",
                    "创建检测", "/workspace/monitoring/runs", new BigDecimal("100")));
        } else if (trust.confidenceScore().compareTo(new BigDecimal("70")) < 0) {
            actions.add(action("improve-trust", "measurement", "high", "提升本轮数据可信度",
                    "可信度为 " + trust.confidenceScore() + "，证据完整度为 " + trust.evidenceCompleteness() + "%",
                    "减少错误决策和客户对报告的质疑", "查看证据", "/workspace/monitoring/runs/" + trust.runId(),
                    new BigDecimal("94")));
        }
        if (!opportunities.isEmpty() && opportunities.getFirst().opportunityScore().compareTo(new BigDecimal("55")) >= 0) {
            PromptOpportunity top = opportunities.getFirst();
            actions.add(action("prompt-gap", "visibility", "high", "补齐高价值 Prompt 缺口",
                    "“" + abbreviate(top.question(), 38) + "”缺席率为 " + top.missingRate() + "%",
                    "提高品牌提及率并缩小竞品差距", "查看机会", "/workspace/growth-center#prompts", top.opportunityScore()));
        }
        if (!citations.claimRisks().isEmpty()) {
            actions.add(action("fact-check", "reputation", "high", "核验 AI 中的品牌主张",
                    citations.claimRisks().size() + " 条品牌回答缺少自有权威来源",
                    "降低错误信息与过时叙事风险", "开始核验", "/workspace/growth-center#citations", new BigDecimal("88")));
        }
        if (latestAudit == null || latestAudit.score() < 70) {
            actions.add(action("technical-audit", "technical", "medium", "完成技术 GEO 审计",
                    latestAudit == null ? "尚未检查官网对 AI Agent 的可访问性" : "最近技术得分为 " + latestAudit.score(),
                    "消除抓取、结构化数据和引用障碍", "立即审计", "/workspace/growth-center#audit", new BigDecimal("82")));
        }
        if (!attribution.referralTrackingReady() || !attribution.botTrackingReady()) {
            actions.add(action("attribution", "attribution", "medium", "打通 AI 流量归因",
                    "Referral 或 Bot 数据仍未完整接入", "证明 GEO 带来的访问、转化与收入",
                    "查看接入", "/workspace/growth-center#attribution", new BigDecimal("78")));
        }
        return actions.stream().sorted((left, right) -> right.score().compareTo(left.score())).limit(8).toList();
    }

    private ActionItem action(String id, String category, String priority, String title, String reason,
                              String impact, String label, String url, BigDecimal score) {
        return new ActionItem(id, category, priority, title, reason, impact, label, url, score);
    }

    private OnboardingStep step(String key, String label, String description, boolean completed, String actionUrl) {
        return new OnboardingStep(key, label, description, completed, actionUrl);
    }

    private List<String> methodologyNotes() {
        return List.of(
                "成功率衡量计划任务中获得有效回答的比例",
                "证据完整度要求回答正文存在，并保留原始响应或可追溯引用源",
                "跨模型一致度比较同一问题在不同平台上的品牌提及判断",
                "综合可信度按成功率 35%、证据完整度 35%、跨模型一致度 30% 计算"
        );
    }

    private String classifyIntent(String question) {
        String value = question == null ? "" : question.toLowerCase(Locale.ROOT);
        if (containsAny(value, "推荐", "哪家", "哪些", "best", "recommend")) return "recommendation";
        if (containsAny(value, "对比", "区别", "还是", "vs", "compare")) return "comparison";
        if (containsAny(value, "价格", "费用", "多少钱", "报价", "price", "cost")) return "purchase";
        if (containsAny(value, "风险", "缺点", "问题", "可靠吗", "risk")) return "risk";
        if (containsAny(value, "怎么", "如何", "教程", "how")) return "solution";
        return "awareness";
    }

    private String recommendedPromptAction(BigDecimal missingRate, int competitors) {
        if (competitors > 0 && missingRate.compareTo(new BigDecimal("50")) >= 0) {
            return "创建竞品对比或选型内容，并补充品牌差异化证据";
        }
        if (missingRate.compareTo(new BigDecimal("50")) >= 0) {
            return "创建直接回答该问题的 FAQ、指南或产品说明页";
        }
        return "强化现有页面中的品牌实体、案例和可引用结论";
    }

    private boolean containsAny(String value, String... needles) {
        for (String needle : needles) if (value.contains(needle)) return true;
        return false;
    }

    private long count(String sql, Long tenantId) {
        Long result = jdbcTemplate.queryForObject(sql, Long.class, tenantId);
        return result == null ? 0 : result;
    }

    private BigDecimal percent(long numerator, long denominator) {
        if (denominator <= 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(numerator).multiply(new BigDecimal("100"))
                .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal decimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal decimal) return decimal;
        if (value instanceof Number number) return BigDecimal.valueOf(number.doubleValue());
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return BigDecimal.ZERO;
        }
    }

    private long toLong(Object value) {
        if (value instanceof Number number) return number.longValue();
        if (value == null) return 0;
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private Long toLongObject(Object value) {
        return value == null ? null : toLong(value);
    }

    private String string(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private LocalDateTime toDateTime(Object... values) {
        for (Object value : values) {
            if (value instanceof Timestamp timestamp) return timestamp.toLocalDateTime();
            if (value instanceof LocalDateTime localDateTime) return localDateTime;
        }
        return null;
    }

    private String abbreviate(String value, int max) {
        if (value == null || value.length() <= max) return value;
        return value.substring(0, max) + "…";
    }
}
