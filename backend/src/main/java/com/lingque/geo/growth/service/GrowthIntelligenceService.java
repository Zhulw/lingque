package com.lingque.geo.growth.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.ActionItem;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.AttributionPlatform;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.AttributionSummary;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CitationDomain;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CitationIntelligence;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CapabilityStatus;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.ClaimRisk;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CommandCenterResponse;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.EvidenceSample;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.EvidenceTrail;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.ImpactProof;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.GrowthStackHealth;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.MetricDelta;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.OnboardingProgress;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.OnboardingStep;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.PromptOpportunity;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.PeriodMetrics;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.RecommendationPower;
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
    private final RecommendationPowerCalculator recommendationPowerCalculator;

    public GrowthIntelligenceService(
            JdbcTemplate jdbcTemplate,
            TenantGuard tenantGuard,
            ObjectMapper objectMapper,
            RecommendationPowerCalculator recommendationPowerCalculator
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
        this.objectMapper = objectMapper;
        this.recommendationPowerCalculator = recommendationPowerCalculator;
    }

    public CommandCenterResponse commandCenter(int requestedDays) {
        Long tenantId = tenantGuard.requireTenantId();
        int days = Math.max(7, Math.min(requestedDays, 365));
        OnboardingProgress onboarding = buildOnboarding(tenantId);
        TrustSummary trust = buildTrust(tenantId);
        List<PromptOpportunity> opportunities = promptOpportunities(tenantId, days, 12);
        CitationIntelligence citations = citationIntelligence(tenantId, days, 10);
        AttributionSummary attribution = attribution(tenantId, days);
        ImpactProof impactProof = impactProof(tenantId, days);
        EvidenceTrail evidenceTrail = evidenceTrail(tenantId, days, 10);
        GrowthStackHealth growthStack = growthStack(tenantId);
        TechnicalAuditSummary latestAudit = latestTechnicalAudit(tenantId);
        List<ActionItem> actions = buildActions(onboarding, trust, opportunities, citations, attribution, latestAudit);
        RecommendationPower recommendationPower = recommendationPower(tenantId, days, trust, impactProof, citations);
        return new CommandCenterResponse(recommendationPower, onboarding, trust, actions, opportunities, citations,
                attribution, impactProof, evidenceTrail, growthStack, latestAudit, LocalDateTime.now());
    }

    private RecommendationPower recommendationPower(
            Long tenantId,
            int days,
            TrustSummary trust,
            ImpactProof impactProof,
            CitationIntelligence citations
    ) {
        Timestamp since = Timestamp.valueOf(LocalDateTime.now().minusDays(days));
        Map<String, Object> recommendation = jdbcTemplate.queryForMap("""
                SELECT COUNT(*) FILTER (WHERE status = 'success') AS samples,
                       COALESCE(100.0 * COUNT(*) FILTER (WHERE status = 'success' AND recommended)
                           / NULLIF(COUNT(*) FILTER (WHERE status = 'success'), 0), 0) AS recommendation_rate
                FROM visibility_response
                WHERE tenant_id = ? AND deleted = 0 AND created_at >= ?
                """, tenantId, since);
        PeriodMetrics current = impactProof.current();
        return recommendationPowerCalculator.calculate(new RecommendationPowerCalculator.Input(
                toLong(recommendation.get("samples")),
                decimal(recommendation.get("recommendation_rate")),
                current.mentionRate(),
                current.visibilityScore(),
                citations.ownedShare(),
                trust.confidenceScore()
        ));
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
                "/workspace/action-center"));

        int completed = (int) steps.stream().filter(OnboardingStep::completed).count();
        int percent = steps.isEmpty() ? 0 : (int) Math.round(completed * 100.0 / steps.size());
        OnboardingStep next = steps.stream().filter(item -> !item.completed()).findFirst().orElse(null);
        return new OnboardingProgress(percent, completed, steps.size(), steps,
                next == null ? "持续监测并执行增长建议" : next.label(),
                next == null ? "/workspace/action-center" : next.actionUrl());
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

    private ImpactProof impactProof(Long tenantId, int days) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime currentStart = now.minusDays(days);
        LocalDateTime baselineStart = currentStart.minusDays(days);
        PeriodMetrics baseline = periodMetrics(tenantId, baselineStart, currentStart);
        PeriodMetrics current = periodMetrics(tenantId, currentStart, now);
        List<MetricDelta> deltas = List.of(
                delta("visibility", "平均可见度", baseline.visibilityScore(), current.visibilityScore(), "分"),
                delta("mentions", "品牌提及率", baseline.mentionRate(), current.mentionRate(), "%"),
                delta("citations", "自有引用率", baseline.ownedCitationRate(), current.ownedCitationRate(), "%"),
                delta("sessions", "AI 会话", BigDecimal.valueOf(baseline.aiSessions()), BigDecimal.valueOf(current.aiSessions()), "次"),
                delta("conversions", "AI 转化", BigDecimal.valueOf(baseline.conversions()), BigDecimal.valueOf(current.conversions()), "次"),
                delta("revenue", "归因收入", baseline.revenue(), current.revenue(), "元")
        );
        long samples = baseline.responseSamples() + current.responseSamples();
        BigDecimal sampleConfidence = BigDecimal.valueOf(Math.min(100, samples * 4));
        BigDecimal trackingConfidence = (current.aiSessions() + baseline.aiSessions()) > 0
                ? new BigDecimal("100") : BigDecimal.ZERO;
        BigDecimal confidence = sampleConfidence.multiply(new BigDecimal("0.65"))
                .add(trackingConfidence.multiply(new BigDecimal("0.35"))).setScale(2, RoundingMode.HALF_UP);
        String level = confidence.compareTo(new BigDecimal("80")) >= 0 ? "high"
                : confidence.compareTo(new BigDecimal("50")) >= 0 ? "medium" : "low";
        List<String> notes = new ArrayList<>();
        notes.add("对比最近 " + days + " 天与此前同长度周期，避免不同统计窗口造成误判");
        if (samples < 20) notes.add("监测回答样本少于 20 条，建议增加 Prompt、平台或检测频率");
        if ((current.aiSessions() + baseline.aiSessions()) == 0) notes.add("尚无 AI Referral 数据，业务结果仅展示为 0，不做虚假推断");
        notes.add("变化反映同期相关性；完成持续监测与转化接入后，可信度会自动提升");
        return new ImpactProof(days, baseline, current, deltas, confidence, level, notes);
    }

    private PeriodMetrics periodMetrics(Long tenantId, LocalDateTime start, LocalDateTime end) {
        Map<String, Object> visibility = jdbcTemplate.queryForMap("""
                SELECT COUNT(*) FILTER (WHERE status = 'success') AS samples,
                       COALESCE(AVG(visibility_score) FILTER (WHERE status = 'success'), 0) AS visibility_score,
                       COALESCE(100.0 * COUNT(*) FILTER (WHERE status = 'success' AND brand_mentioned)
                           / NULLIF(COUNT(*) FILTER (WHERE status = 'success'), 0), 0) AS mention_rate,
                       COALESCE(100.0 * COUNT(*) FILTER (WHERE status = 'success' AND EXISTS (
                           SELECT 1 FROM visibility_source s WHERE s.response_id = visibility_response.id
                           AND s.deleted = 0 AND s.is_owned = TRUE))
                           / NULLIF(COUNT(*) FILTER (WHERE status = 'success'), 0), 0) AS owned_citation_rate
                FROM visibility_response
                WHERE tenant_id = ? AND deleted = 0 AND created_at >= ? AND created_at < ?
                """, tenantId, Timestamp.valueOf(start), Timestamp.valueOf(end));
        Map<String, Object> referral = jdbcTemplate.queryForMap("""
                SELECT COUNT(DISTINCT session_id) FILTER (WHERE is_ai) AS sessions,
                       COUNT(*) FILTER (WHERE is_ai AND event_type = 'conversion') AS conversions,
                       COALESCE(SUM(event_value) FILTER (WHERE is_ai AND event_type = 'conversion'), 0) AS revenue
                FROM ai_referral_event
                WHERE tenant_id = ? AND created_at >= ? AND created_at < ?
                """, tenantId, Timestamp.valueOf(start), Timestamp.valueOf(end));
        return new PeriodMetrics(decimal(visibility.get("visibility_score")).setScale(2, RoundingMode.HALF_UP),
                decimal(visibility.get("mention_rate")).setScale(2, RoundingMode.HALF_UP),
                decimal(visibility.get("owned_citation_rate")).setScale(2, RoundingMode.HALF_UP),
                toLong(referral.get("sessions")), toLong(referral.get("conversions")),
                decimal(referral.get("revenue")).setScale(2, RoundingMode.HALF_UP),
                toLong(visibility.get("samples")));
    }

    private MetricDelta delta(String key, String label, BigDecimal baseline, BigDecimal current, String unit) {
        BigDecimal change = current.subtract(baseline).setScale(2, RoundingMode.HALF_UP);
        BigDecimal changePercent = baseline.signum() == 0
                ? (current.signum() == 0 ? BigDecimal.ZERO : new BigDecimal("100"))
                : change.multiply(new BigDecimal("100")).divide(baseline.abs(), 2, RoundingMode.HALF_UP);
        String direction = change.signum() > 0 ? "up" : change.signum() < 0 ? "down" : "flat";
        return new MetricDelta(key, label, baseline, current, change, changePercent, unit, direction);
    }

    private EvidenceTrail evidenceTrail(Long tenantId, int days, int limit) {
        Timestamp since = Timestamp.valueOf(LocalDateTime.now().minusDays(days));
        Map<String, Object> totals = jdbcTemplate.queryForMap("""
                SELECT COUNT(*) FILTER (WHERE status = 'success') AS total,
                       COUNT(*) FILTER (WHERE status = 'success' AND answer IS NOT NULL
                           AND length(trim(answer)) > 0 AND (raw_json IS NOT NULL OR EXISTS (
                           SELECT 1 FROM visibility_source s WHERE s.response_id = visibility_response.id
                           AND s.deleted = 0))) AS traceable
                FROM visibility_response WHERE tenant_id = ? AND deleted = 0 AND created_at >= ?
                """, tenantId, since);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT r.id, r.run_id, r.question, r.provider, r.model, r.brand_mentioned,
                       r.visibility_score, r.answer, r.created_at,
                       (SELECT COUNT(*) FROM visibility_source s WHERE s.response_id = r.id AND s.deleted = 0) AS source_count,
                       (SELECT s.source_url FROM visibility_source s WHERE s.response_id = r.id AND s.deleted = 0
                           ORDER BY s.is_owned DESC, s.created_at ASC LIMIT 1) AS primary_source
                FROM visibility_response r
                WHERE r.tenant_id = ? AND r.deleted = 0 AND r.status = 'success' AND r.created_at >= ?
                ORDER BY r.created_at DESC LIMIT ?
                """, tenantId, since, limit);
        List<EvidenceSample> samples = rows.stream().map(row -> new EvidenceSample(
                toLongObject(row.get("id")), toLongObject(row.get("run_id")), string(row.get("question")),
                string(row.get("provider")), string(row.get("model")), Boolean.TRUE.equals(row.get("brand_mentioned")),
                decimal(row.get("visibility_score")).setScale(2, RoundingMode.HALF_UP),
                (int) toLong(row.get("source_count")), string(row.get("primary_source")),
                abbreviate(string(row.get("answer")), 180), toDateTime(row.get("created_at")),
                "/workspace/monitoring/runs/" + row.get("run_id"))).toList();
        long total = toLong(totals.get("total"));
        long traceable = toLong(totals.get("traceable"));
        return new EvidenceTrail(total, traceable, percent(traceable, total), samples);
    }

    private GrowthStackHealth growthStack(Long tenantId) {
        List<CapabilityStatus> capabilities = List.of(
                capability("brand", "品牌事实资产", "品牌档案与知识库是所有生成和监测的事实基础",
                        safeCount("SELECT COUNT(*) FROM brand_knowledge_item WHERE tenant_id = ? AND deleted = 0", tenantId), 5,
                        "完善知识库", "/workspace/brand?section=knowledge"),
                capability("monitoring", "多平台监测", "形成稳定基线并持续积累可追溯回答样本",
                        safeCount("SELECT COUNT(*) FROM visibility_run WHERE tenant_id = ? AND deleted = 0 AND status IN ('completed','partial_failed')", tenantId), 1,
                        "创建检测", "/workspace/monitoring/runs"),
                capability("content", "内容生产发布", "把 Prompt 缺口转化为已发布、可引用的内容",
                        safeCount("SELECT COUNT(*) FROM article WHERE tenant_id = ? AND deleted = 0 AND status = 'PUBLISHED'", tenantId), 1,
                        "进入内容创作", "/workspace/articles"),
                capability("attribution", "转化与收入归因", "识别 AI 来源会话并回传咨询、注册或成交事件",
                        safeCount("SELECT COUNT(*) FROM ai_referral_event WHERE tenant_id = ?", tenantId), 1,
                        "接入归因", "/workspace/referral-analytics"),
                capability("automation", "定时自动化", "定时监测、内容任务和周期报告持续运行",
                        safeCount("SELECT COUNT(*) FROM automation WHERE tenant_id = ? AND deleted = 0 AND status = 'ACTIVE'", tenantId), 1,
                        "配置自动化", "/workspace/automations"),
                capability("alerts", "异常预警", "可见度、引用和竞争态势发生变化时及时通知",
                        safeCount("SELECT COUNT(*) FROM alert_rule WHERE tenant_id = ? AND deleted = 0 AND is_active = TRUE", tenantId), 1,
                        "配置预警", "/workspace/alert"),
                capability("collaboration", "团队执行协作", "建议能够分配、跟进、审批并保留协作记录",
                        safeCount("SELECT COUNT(*) FROM collaboration_task WHERE tenant_id = ? AND deleted = 0", tenantId), 1,
                        "创建协作任务", "/workspace/collaboration"),
                capability("integrations", "第三方数据集成", "连接 Webhook、机器人或业务系统形成数据闭环",
                        safeCount("SELECT COUNT(*) FROM integration_config WHERE tenant_id = ? AND deleted = 0 AND enabled = 1 AND status = 'connected'", tenantId), 1,
                        "打开集成中心", "/workspace/integrations")
        );
        int ready = (int) capabilities.stream().filter(CapabilityStatus::ready).count();
        return new GrowthStackHealth(ready, capabilities.size(),
                (int) Math.round(ready * 100.0 / capabilities.size()), capabilities);
    }

    private CapabilityStatus capability(String key, String label, String description, long records, long required,
                                        String actionLabel, String actionUrl) {
        return new CapabilityStatus(key, label, description, records >= required, records, actionLabel, actionUrl);
    }

    private long safeCount(String sql, Long tenantId) {
        try {
            Long result = jdbcTemplate.queryForObject(sql, Long.class, tenantId);
            return result == null ? 0 : result;
        } catch (Exception ignored) {
            return 0;
        }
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
                    "提高品牌提及率并缩小竞品差距", "查看机会", "/workspace/opportunities", top.opportunityScore()));
        }
        if (!citations.claimRisks().isEmpty()) {
            actions.add(action("fact-check", "reputation", "high", "核验 AI 中的品牌主张",
                    citations.claimRisks().size() + " 条品牌回答缺少自有权威来源",
                    "降低错误信息与过时叙事风险", "开始核验", "/workspace/action-center#citations", new BigDecimal("88")));
        }
        if (latestAudit == null || latestAudit.score() < 70) {
            actions.add(action("technical-audit", "technical", "medium", "完成技术 GEO 审计",
                    latestAudit == null ? "尚未检查官网对 AI Agent 的可访问性" : "最近技术得分为 " + latestAudit.score(),
                    "消除抓取、结构化数据和引用障碍", "立即审计", "/workspace/action-center#audit", new BigDecimal("82")));
        }
        if (!attribution.referralTrackingReady() || !attribution.botTrackingReady()) {
            actions.add(action("attribution", "attribution", "medium", "打通 AI 流量归因",
                    "Referral 或 Bot 数据仍未完整接入", "证明 GEO 带来的访问、转化与收入",
                    "查看接入", "/workspace/results", new BigDecimal("78")));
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
