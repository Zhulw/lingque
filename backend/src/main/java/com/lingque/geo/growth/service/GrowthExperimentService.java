package com.lingque.geo.growth.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.GrowthExperimentItem;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.GrowthExperimentRequest;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.PeriodMetrics;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GrowthExperimentService {

    private static final Set<String> TARGET_METRICS = Set.of(
            "visibility", "mention_rate", "citation_rate", "ai_sessions", "conversions", "revenue");

    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;

    public GrowthExperimentService(JdbcTemplate jdbcTemplate, TenantGuard tenantGuard) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
    }

    public List<GrowthExperimentItem> list() {
        Long tenantId = tenantGuard.requireTenantId();
        return jdbcTemplate.queryForList("""
                SELECT * FROM geo_growth_experiment
                WHERE tenant_id = ? AND deleted = 0 ORDER BY created_at DESC LIMIT 100
                """, tenantId).stream().map(this::toItem).toList();
    }

    @Transactional
    public GrowthExperimentItem create(GrowthExperimentRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        String metric = normalizeMetric(request.targetMetric());
        int duration = Math.max(7, Math.min(request.durationDays() == null ? 30 : request.durationDays(), 180));
        BigDecimal cost = request.investmentCost() == null ? BigDecimal.ZERO : request.investmentCost().max(BigDecimal.ZERO);
        Long id = jdbcTemplate.queryForObject("""
                INSERT INTO geo_growth_experiment
                    (tenant_id, created_by, name, hypothesis, target_metric, target_value,
                     duration_days, investment_cost, related_article_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, tenantId, userId, request.name().trim(), request.hypothesis().trim(), metric,
                request.targetValue(), duration, cost, request.relatedArticleId());
        return load(tenantId, id);
    }

    @Transactional
    public GrowthExperimentItem start(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        GrowthExperimentItem item = load(tenantId, id);
        if (!"draft".equals(item.status())) throw new BizException("仅草稿实验可以启动");
        LocalDateTime now = LocalDateTime.now();
        PeriodMetrics baseline = metrics(tenantId, now.minusDays(item.durationDays()), now);
        jdbcTemplate.update("""
                UPDATE geo_growth_experiment SET status = 'running', started_at = ?, updated_at = ?,
                    baseline_visibility = ?, baseline_mention_rate = ?, baseline_citation_rate = ?,
                    baseline_ai_sessions = ?, baseline_conversions = ?, baseline_revenue = ?
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, Timestamp.valueOf(now), Timestamp.valueOf(now), baseline.visibilityScore(), baseline.mentionRate(),
                baseline.ownedCitationRate(), baseline.aiSessions(), baseline.conversions(), baseline.revenue(), id, tenantId);
        return load(tenantId, id);
    }

    @Transactional
    public GrowthExperimentItem complete(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        GrowthExperimentItem item = load(tenantId, id);
        if (!"running".equals(item.status())) throw new BizException("仅进行中的实验可以完成");
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = item.startedAt() == null ? now.minusDays(item.durationDays()) : item.startedAt();
        PeriodMetrics result = metrics(tenantId, start, now);
        BigDecimal baselineValue = metricValue(item.targetMetric(), item.baseline());
        BigDecimal resultValue = metricValue(item.targetMetric(), result);
        BigDecimal lift = baselineValue.signum() == 0
                ? (resultValue.signum() == 0 ? BigDecimal.ZERO : new BigDecimal("100"))
                : resultValue.subtract(baselineValue).multiply(new BigDecimal("100"))
                    .divide(baselineValue.abs(), 2, RoundingMode.HALF_UP);
        boolean targetReached = item.targetValue() == null || resultValue.compareTo(item.targetValue()) >= 0;
        String summary = "目标指标由 " + baselineValue.stripTrailingZeros().toPlainString() + " 变化至 "
                + resultValue.stripTrailingZeros().toPlainString() + "，提升 " + lift.stripTrailingZeros().toPlainString()
                + "%；" + (targetReached ? "达到实验目标" : "尚未达到目标，建议复盘内容、渠道与样本周期");
        jdbcTemplate.update("""
                UPDATE geo_growth_experiment SET status = 'completed', completed_at = ?, updated_at = ?,
                    result_visibility = ?, result_mention_rate = ?, result_citation_rate = ?,
                    result_ai_sessions = ?, result_conversions = ?, result_revenue = ?,
                    result_lift = ?, result_summary = ?
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, Timestamp.valueOf(now), Timestamp.valueOf(now), result.visibilityScore(), result.mentionRate(),
                result.ownedCitationRate(), result.aiSessions(), result.conversions(), result.revenue(),
                lift, summary, id, tenantId);
        return load(tenantId, id);
    }

    @Transactional
    public GrowthExperimentItem cancel(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        GrowthExperimentItem item = load(tenantId, id);
        if ("completed".equals(item.status()) || "cancelled".equals(item.status())) {
            throw new BizException("该实验已结束");
        }
        jdbcTemplate.update("""
                UPDATE geo_growth_experiment SET status = 'cancelled', updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, id, tenantId);
        return load(tenantId, id);
    }

    private GrowthExperimentItem load(Long tenantId, Long id) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT * FROM geo_growth_experiment WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, id, tenantId);
        if (rows.isEmpty()) throw new BizException("增长实验不存在或无权访问");
        return toItem(rows.getFirst());
    }

    private PeriodMetrics metrics(Long tenantId, LocalDateTime start, LocalDateTime end) {
        Map<String, Object> visibility = jdbcTemplate.queryForMap("""
                SELECT COUNT(*) FILTER (WHERE status = 'success') AS samples,
                       COALESCE(AVG(visibility_score) FILTER (WHERE status = 'success'), 0) AS visibility,
                       COALESCE(100.0 * COUNT(*) FILTER (WHERE status = 'success' AND brand_mentioned)
                         / NULLIF(COUNT(*) FILTER (WHERE status = 'success'), 0), 0) AS mention_rate,
                       COALESCE(100.0 * COUNT(*) FILTER (WHERE status = 'success' AND EXISTS (
                         SELECT 1 FROM visibility_source s WHERE s.response_id = visibility_response.id
                         AND s.deleted = 0 AND s.is_owned = TRUE))
                         / NULLIF(COUNT(*) FILTER (WHERE status = 'success'), 0), 0) AS citation_rate
                FROM visibility_response WHERE tenant_id = ? AND deleted = 0 AND created_at >= ? AND created_at < ?
                """, tenantId, Timestamp.valueOf(start), Timestamp.valueOf(end));
        Map<String, Object> referral = jdbcTemplate.queryForMap("""
                SELECT COUNT(DISTINCT session_id) FILTER (WHERE is_ai) AS sessions,
                       COUNT(*) FILTER (WHERE is_ai AND event_type = 'conversion') AS conversions,
                       COALESCE(SUM(event_value) FILTER (WHERE is_ai AND event_type = 'conversion'), 0) AS revenue
                FROM ai_referral_event WHERE tenant_id = ? AND created_at >= ? AND created_at < ?
                """, tenantId, Timestamp.valueOf(start), Timestamp.valueOf(end));
        return new PeriodMetrics(decimal(visibility.get("visibility")), decimal(visibility.get("mention_rate")),
                decimal(visibility.get("citation_rate")), number(referral.get("sessions")),
                number(referral.get("conversions")), decimal(referral.get("revenue")), number(visibility.get("samples")));
    }

    private GrowthExperimentItem toItem(Map<String, Object> row) {
        PeriodMetrics baseline = period(row, "baseline_");
        PeriodMetrics result = period(row, "result_");
        return new GrowthExperimentItem(numberObject(row.get("id")), text(row.get("name")), text(row.get("hypothesis")),
                text(row.get("target_metric")), decimalNullable(row.get("target_value")), (int) number(row.get("duration_days")),
                decimal(row.get("investment_cost")), numberObject(row.get("related_article_id")), text(row.get("status")),
                baseline, result, decimalNullable(row.get("result_lift")), text(row.get("result_summary")),
                dateTime(row.get("started_at")), dateTime(row.get("completed_at")), dateTime(row.get("created_at")));
    }

    private PeriodMetrics period(Map<String, Object> row, String prefix) {
        Object visibility = row.get(prefix + "visibility");
        if (visibility == null) return null;
        return new PeriodMetrics(decimal(visibility), decimal(row.get(prefix + "mention_rate")),
                decimal(row.get(prefix + "citation_rate")), number(row.get(prefix + "ai_sessions")),
                number(row.get(prefix + "conversions")), decimal(row.get(prefix + "revenue")), 0);
    }

    private BigDecimal metricValue(String metric, PeriodMetrics values) {
        if (values == null) return BigDecimal.ZERO;
        return switch (metric) {
            case "visibility" -> values.visibilityScore();
            case "mention_rate" -> values.mentionRate();
            case "citation_rate" -> values.ownedCitationRate();
            case "ai_sessions" -> BigDecimal.valueOf(values.aiSessions());
            case "conversions" -> BigDecimal.valueOf(values.conversions());
            case "revenue" -> values.revenue();
            default -> BigDecimal.ZERO;
        };
    }

    private String normalizeMetric(String metric) {
        String value = metric == null ? "" : metric.trim().toLowerCase();
        if (!TARGET_METRICS.contains(value)) throw new BizException("不支持的实验目标指标");
        return value;
    }

    private long number(Object value) { return value instanceof Number n ? n.longValue() : 0L; }
    private Long numberObject(Object value) { return value == null ? null : number(value); }
    private BigDecimal decimal(Object value) { return value == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(value)).setScale(2, RoundingMode.HALF_UP); }
    private BigDecimal decimalNullable(Object value) { return value == null ? null : decimal(value); }
    private String text(Object value) { return value == null ? "" : String.valueOf(value); }
    private LocalDateTime dateTime(Object value) {
        if (value instanceof Timestamp timestamp) return timestamp.toLocalDateTime();
        if (value instanceof LocalDateTime localDateTime) return localDateTime;
        return null;
    }
}
