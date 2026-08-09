package com.lingque.geo.platform.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.platform.dto.PlatformDashboardResponse;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class PlatformDashboardService {
    private static final Logger log = LoggerFactory.getLogger(PlatformDashboardService.class);

    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;

    public PlatformDashboardService(JdbcTemplate jdbcTemplate, TenantGuard tenantGuard) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
    }

    public PlatformDashboardResponse getDashboard() {
        tenantGuard.requirePlatformAdmin();

        PlatformDashboardResponse.Summary summary = loadSummary();
        List<PlatformDashboardResponse.DailyGrowth> growth = loadGrowth();
        List<PlatformDashboardResponse.TenantHealth> health = loadTenantHealth();
        List<PlatformDashboardResponse.NameValue> subscriptionDistribution = loadSubscriptionDistribution();
        List<PlatformDashboardResponse.AiUsageDay> aiUsageTrend = loadAiUsageTrend();
        List<PlatformDashboardResponse.ReviewDay> reviewTrend = loadReviewTrend();
        List<PlatformDashboardResponse.VisibilityRunDay> visibilityTrend = loadVisibilityTrend();

        return new PlatformDashboardResponse(
                summary, growth, health, buildQueue(summary),
                subscriptionDistribution, aiUsageTrend, reviewTrend, visibilityTrend);
    }

    private PlatformDashboardResponse.Summary loadSummary() {
        try {
            Map<String, Object> row = jdbcTemplate.queryForMap("""
                SELECT
                  (SELECT COUNT(*) FROM tenant WHERE deleted = 0) total_tenants,
                  (SELECT COUNT(*) FROM tenant WHERE deleted = 0 AND status = 'ACTIVE') active_tenants,
                  (SELECT COUNT(*) FROM sys_user WHERE deleted = 0 AND role <> 'PLATFORM_ADMIN') total_users,
                  (SELECT COUNT(*) FROM sys_user WHERE deleted = 0 AND role <> 'PLATFORM_ADMIN' AND status = 'ACTIVE') active_users,
                  (SELECT COUNT(*) FROM tenant_subscription WHERE deleted = 0 AND status = 'ACTIVE') active_subscriptions,
                  (SELECT COUNT(*) FROM enterprise_certification WHERE deleted = 0 AND status = 'PENDING') pending_certifications,
                  (SELECT COUNT(*) FROM article WHERE deleted = 0 AND review_status = 'pending') pending_articles,
                  (SELECT COUNT(*) FROM visibility_run WHERE deleted = 0 AND status IN ('failed','partial_failed')
                    AND created_at >= NOW() - INTERVAL '24 hours') failed_runs_24h,
                  (SELECT COUNT(*) FROM sys_user WHERE deleted = 0 AND role <> 'PLATFORM_ADMIN' AND created_at >= CURRENT_DATE) today_users,
                  (SELECT COUNT(*) FROM article WHERE deleted = 0 AND created_at >= CURRENT_DATE) today_articles,
                  (SELECT COUNT(*) FROM article WHERE deleted = 0) total_articles,
                  (SELECT COALESCE(SUM(amount), 0) FROM recharge_order
                    WHERE status = 'SUCCESS' AND pay_time >= date_trunc('month', NOW())) monthly_income,
                  (SELECT COUNT(*) FROM ai_api_usage WHERE deleted = 0 AND created_at >= CURRENT_DATE) today_ai_requests,
                  (SELECT COALESCE(SUM(estimated_cost), 0) FROM ai_api_usage WHERE deleted = 0 AND created_at >= CURRENT_DATE) today_ai_cost,
                  (SELECT COUNT(*) FROM visibility_run WHERE deleted = 0 AND created_at >= CURRENT_DATE) today_visibility_runs,
                  (SELECT COUNT(*) FROM visibility_run WHERE deleted = 0
                    AND status IN ('success','partial_failed')
                    AND created_at >= NOW() - INTERVAL '24 hours') ok_runs_24h,
                  (SELECT COUNT(*) FROM visibility_run WHERE deleted = 0
                    AND status IN ('failed')
                    AND created_at >= NOW() - INTERVAL '24 hours') fail_runs_24h
                """);
            return new PlatformDashboardResponse.Summary(
                    number(row, "total_tenants"), number(row, "active_tenants"),
                    number(row, "total_users"), number(row, "active_users"),
                    number(row, "active_subscriptions"), number(row, "pending_certifications"),
                    number(row, "pending_articles"), number(row, "failed_runs_24h"),
                    number(row, "today_users"), number(row, "today_articles"),
                    number(row, "total_articles"), decimal(row, "monthly_income"),
                    number(row, "today_ai_requests"), decimal(row, "today_ai_cost"),
                    number(row, "today_visibility_runs"),
                    number(row, "ok_runs_24h"), number(row, "fail_runs_24h"));
        } catch (DataAccessException exception) {
            log.warn("Platform dashboard summary is temporarily unavailable", exception);
            return emptySummary();
        }
    }

    private List<PlatformDashboardResponse.DailyGrowth> loadGrowth() {
        try {
            return jdbcTemplate.query("""
                SELECT TO_CHAR(d, 'MM-DD') dstr,
                       (SELECT COUNT(*) FROM sys_user u WHERE u.deleted = 0 AND u.role <> 'PLATFORM_ADMIN'
                         AND u.created_at >= d AND u.created_at < d + INTERVAL '1 day') new_users,
                       (SELECT COUNT(*) FROM tenant t WHERE t.deleted = 0
                         AND t.created_at >= d AND t.created_at < d + INTERVAL '1 day') new_tenants,
                       (SELECT COUNT(*) FROM article a WHERE a.deleted = 0
                         AND a.created_at >= d AND a.created_at < d + INTERVAL '1 day') new_articles
                FROM GENERATE_SERIES(CURRENT_DATE - INTERVAL '6 days', CURRENT_DATE, INTERVAL '1 day') d
                ORDER BY d
                """, (rs, index) -> new PlatformDashboardResponse.DailyGrowth(
                    rs.getString("dstr"), rs.getLong("new_users"), rs.getLong("new_tenants"), rs.getLong("new_articles")));
        } catch (DataAccessException exception) {
            log.warn("Platform dashboard growth trend is temporarily unavailable", exception);
            return List.of();
        }
    }

    private List<PlatformDashboardResponse.TenantHealth> loadTenantHealth() {
        try {
            return jdbcTemplate.query("""
                SELECT t.id, t.name, t.status,
                       (SELECT COUNT(*) FROM sys_user u WHERE u.tenant_id = t.id AND u.deleted = 0) user_count,
                       (SELECT COUNT(*) FROM sys_user u WHERE u.tenant_id = t.id AND u.deleted = 0 AND u.status = 'ACTIVE') active_user_count,
                       (SELECT COUNT(*) FROM article a WHERE a.tenant_id = t.id AND a.deleted = 0) article_count,
                       (SELECT COUNT(*) FROM visibility_run v WHERE v.tenant_id = t.id AND v.deleted = 0) run_count,
                       GREATEST(
                         (SELECT MAX(u.updated_at) FROM sys_user u WHERE u.tenant_id = t.id AND u.deleted = 0),
                         (SELECT MAX(a.updated_at) FROM article a WHERE a.tenant_id = t.id AND a.deleted = 0),
                         (SELECT MAX(v.updated_at) FROM visibility_run v WHERE v.tenant_id = t.id AND v.deleted = 0)
                       ) last_activity,
                       (SELECT p.name FROM tenant_subscription ts
                          JOIN subscription_plan p ON p.id = ts.plan_id AND p.deleted = 0
                          WHERE ts.tenant_id = t.id AND ts.deleted = 0 AND ts.status = 'ACTIVE'
                          ORDER BY ts.created_at DESC LIMIT 1) plan_name,
                       (SELECT ts.status FROM tenant_subscription ts
                          WHERE ts.tenant_id = t.id AND ts.deleted = 0
                          ORDER BY ts.created_at DESC LIMIT 1) subscription_status,
                       (SELECT ts.end_date FROM tenant_subscription ts
                          WHERE ts.tenant_id = t.id AND ts.deleted = 0
                          ORDER BY ts.created_at DESC LIMIT 1) subscription_end_date
                FROM tenant t WHERE t.deleted = 0
                ORDER BY last_activity DESC NULLS LAST, t.created_at DESC
                LIMIT 10
                """, (rs, index) -> {
            long activeUsers = rs.getLong("active_user_count");
            java.sql.Timestamp activity = rs.getTimestamp("last_activity");
            String status = rs.getString("status");
            String state = !"ACTIVE".equalsIgnoreCase(status) ? "suspended"
                    : activeUsers == 0 || activity == null
                    || activity.toInstant().isBefore(java.time.Instant.now().minus(30, java.time.temporal.ChronoUnit.DAYS))
                    ? "at_risk" : "healthy";
            java.sql.Timestamp endDate = rs.getTimestamp("subscription_end_date");
            return new PlatformDashboardResponse.TenantHealth(
                    rs.getLong("id"), rs.getString("name"), status,
                    rs.getLong("user_count"), activeUsers, rs.getLong("article_count"),
                    rs.getLong("run_count"), activity == null ? null : activity.toInstant().toString(), state,
                    rs.getString("plan_name"), rs.getString("subscription_status"),
                    endDate == null ? null : endDate.toInstant().toString());
            });
        } catch (DataAccessException exception) {
            log.warn("Platform dashboard tenant health is temporarily unavailable", exception);
            return List.of();
        }
    }

    private List<PlatformDashboardResponse.NameValue> loadSubscriptionDistribution() {
        try {
            return jdbcTemplate.query("""
                SELECT p.name, COUNT(*) cnt
                FROM tenant_subscription ts
                JOIN subscription_plan p ON p.id = ts.plan_id AND p.deleted = 0
                WHERE ts.deleted = 0 AND ts.status = 'ACTIVE'
                GROUP BY p.name
                ORDER BY cnt DESC
                """, (rs, index) -> new PlatformDashboardResponse.NameValue(
                    rs.getString("name"), rs.getLong("cnt")));
        } catch (DataAccessException exception) {
            log.warn("Platform dashboard subscription distribution is temporarily unavailable", exception);
            return List.of();
        }
    }

    private List<PlatformDashboardResponse.AiUsageDay> loadAiUsageTrend() {
        try {
            return jdbcTemplate.query("""
                SELECT TO_CHAR(d, 'MM-DD') dstr,
                       (SELECT COUNT(*) FROM ai_api_usage u WHERE u.deleted = 0
                         AND u.created_at >= d AND u.created_at < d + INTERVAL '1 day') requests,
                       (SELECT COALESCE(SUM(u.estimated_cost), 0) FROM ai_api_usage u WHERE u.deleted = 0
                         AND u.created_at >= d AND u.created_at < d + INTERVAL '1 day') cost
                FROM GENERATE_SERIES(CURRENT_DATE - INTERVAL '6 days', CURRENT_DATE, INTERVAL '1 day') d
                ORDER BY d
                """, (rs, index) -> new PlatformDashboardResponse.AiUsageDay(
                    rs.getString("dstr"), rs.getLong("requests"), rs.getBigDecimal("cost")));
        } catch (DataAccessException exception) {
            log.warn("Platform dashboard AI usage trend is temporarily unavailable", exception);
            return List.of();
        }
    }

    private List<PlatformDashboardResponse.ReviewDay> loadReviewTrend() {
        try {
            return jdbcTemplate.query("""
                SELECT TO_CHAR(d, 'MM-DD') dstr,
                       (SELECT COUNT(*) FROM article a WHERE a.deleted = 0
                         AND a.created_at >= d AND a.created_at < d + INTERVAL '1 day') new_articles,
                       (SELECT COUNT(*) FROM article a WHERE a.deleted = 0
                         AND a.review_status = 'approved'
                         AND a.updated_at >= d AND a.updated_at < d + INTERVAL '1 day') approved,
                       (SELECT COUNT(*) FROM article a WHERE a.deleted = 0
                         AND a.review_status = 'rejected'
                         AND a.updated_at >= d AND a.updated_at < d + INTERVAL '1 day') rejected
                FROM GENERATE_SERIES(CURRENT_DATE - INTERVAL '6 days', CURRENT_DATE, INTERVAL '1 day') d
                ORDER BY d
                """, (rs, index) -> new PlatformDashboardResponse.ReviewDay(
                    rs.getString("dstr"), rs.getLong("new_articles"),
                    rs.getLong("approved"), rs.getLong("rejected")));
        } catch (DataAccessException exception) {
            log.warn("Platform dashboard review trend is temporarily unavailable", exception);
            return List.of();
        }
    }

    private List<PlatformDashboardResponse.VisibilityRunDay> loadVisibilityTrend() {
        try {
            return jdbcTemplate.query("""
                SELECT TO_CHAR(d, 'MM-DD') dstr,
                       (SELECT COUNT(*) FROM visibility_run v WHERE v.deleted = 0
                         AND v.status IN ('success','partial_failed')
                         AND v.created_at >= d AND v.created_at < d + INTERVAL '1 day') success,
                       (SELECT COUNT(*) FROM visibility_run v WHERE v.deleted = 0
                         AND v.status IN ('failed')
                         AND v.created_at >= d AND v.created_at < d + INTERVAL '1 day') failed
                FROM GENERATE_SERIES(CURRENT_DATE - INTERVAL '6 days', CURRENT_DATE, INTERVAL '1 day') d
                ORDER BY d
                """, (rs, index) -> new PlatformDashboardResponse.VisibilityRunDay(
                    rs.getString("dstr"), rs.getLong("success"), rs.getLong("failed")));
        } catch (DataAccessException exception) {
            log.warn("Platform dashboard visibility trend is temporarily unavailable", exception);
            return List.of();
        }
    }

    private List<PlatformDashboardResponse.OperationItem> buildQueue(PlatformDashboardResponse.Summary summary) {
        List<PlatformDashboardResponse.OperationItem> items = new ArrayList<>();
        if (summary.pendingCertifications() > 0) items.add(new PlatformDashboardResponse.OperationItem(
                "certification", "high", "企业认证待处理", "及时审核可减少企业用户开通等待时间。",
                summary.pendingCertifications(), "去审核", "/platform/certifications"));
        if (summary.pendingArticles() > 0) items.add(new PlatformDashboardResponse.OperationItem(
                "content", "medium", "内容审核积压", "待审核内容可能阻塞租户发布流程。",
                summary.pendingArticles(), "处理内容", "/platform/content?reviewStatus=pending"));
        if (summary.failedVisibilityRuns24h() > 0) items.add(new PlatformDashboardResponse.OperationItem(
                "visibility", "high", "监测任务异常", "过去 24 小时存在失败或部分失败的可见度任务。",
                summary.failedVisibilityRuns24h(), "查看租户", "/platform/users"));
        if (items.isEmpty()) items.add(new PlatformDashboardResponse.OperationItem(
                "stable", "low", "当前无高优先级待办", "平台审核与核心任务运行状态正常。",
                0L, "查看内容", "/platform/content"));
        return items;
    }

    private long number(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private BigDecimal decimal(Map<String, Object> row, String key) {
        Object value = row.get(key);
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        return value instanceof Number number
                ? BigDecimal.valueOf(number.doubleValue())
                : BigDecimal.ZERO;
    }

    private PlatformDashboardResponse.Summary emptySummary() {
        return new PlatformDashboardResponse.Summary(
                0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L,
                0L, BigDecimal.ZERO, 0L, BigDecimal.ZERO, 0L, 0L, 0L);
    }
}
