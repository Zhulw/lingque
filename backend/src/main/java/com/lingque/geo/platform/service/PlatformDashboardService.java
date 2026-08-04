package com.lingque.geo.platform.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.platform.dto.PlatformDashboardResponse;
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
        PlatformDashboardResponse.Summary summary;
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
                    AND updated_at >= NOW() - INTERVAL '24 hours') failed_runs_24h,
                  (SELECT COUNT(*) FROM sys_user WHERE deleted = 0 AND role <> 'PLATFORM_ADMIN' AND created_at >= CURRENT_DATE) today_users,
                  (SELECT COUNT(*) FROM article WHERE deleted = 0 AND created_at >= CURRENT_DATE) today_articles
                """);
            summary = new PlatformDashboardResponse.Summary(
                    number(row, "total_tenants"), number(row, "active_tenants"),
                    number(row, "total_users"), number(row, "active_users"),
                    number(row, "active_subscriptions"), number(row, "pending_certifications"),
                    number(row, "pending_articles"), number(row, "failed_runs_24h"),
                    number(row, "today_users"), number(row, "today_articles"));
        } catch (DataAccessException exception) {
            log.warn("Platform dashboard summary is temporarily unavailable", exception);
            summary = emptySummary();
        }

        List<PlatformDashboardResponse.DailyGrowth> growth;
        try {
            growth = jdbcTemplate.query("""
                SELECT TO_CHAR(day, 'MM-DD') day,
                       (SELECT COUNT(*) FROM sys_user u WHERE u.deleted = 0 AND u.role <> 'PLATFORM_ADMIN'
                         AND u.created_at >= day AND u.created_at < day + INTERVAL '1 day') new_users,
                       (SELECT COUNT(*) FROM tenant t WHERE t.deleted = 0
                         AND t.created_at >= day AND t.created_at < day + INTERVAL '1 day') new_tenants,
                       (SELECT COUNT(*) FROM article a WHERE a.deleted = 0
                         AND a.created_at >= day AND a.created_at < day + INTERVAL '1 day') new_articles
                FROM GENERATE_SERIES(CURRENT_DATE - INTERVAL '6 days', CURRENT_DATE, INTERVAL '1 day') day
                ORDER BY day
                """, (rs, index) -> new PlatformDashboardResponse.DailyGrowth(
                    rs.getString("day"), rs.getLong("new_users"), rs.getLong("new_tenants"), rs.getLong("new_articles")));
        } catch (DataAccessException exception) {
            log.warn("Platform dashboard growth trend is temporarily unavailable", exception);
            growth = List.of();
        }

        List<PlatformDashboardResponse.TenantHealth> health;
        try {
            health = jdbcTemplate.query("""
                SELECT t.id, t.name, t.status,
                       (SELECT COUNT(*) FROM sys_user u WHERE u.tenant_id = t.id AND u.deleted = 0) user_count,
                       (SELECT COUNT(*) FROM sys_user u WHERE u.tenant_id = t.id AND u.deleted = 0 AND u.status = 'ACTIVE') active_user_count,
                       (SELECT COUNT(*) FROM article a WHERE a.tenant_id = t.id AND a.deleted = 0) article_count,
                       (SELECT COUNT(*) FROM visibility_run v WHERE v.tenant_id = t.id AND v.deleted = 0) run_count,
                       GREATEST(
                         (SELECT MAX(u.updated_at) FROM sys_user u WHERE u.tenant_id = t.id AND u.deleted = 0),
                         (SELECT MAX(a.updated_at) FROM article a WHERE a.tenant_id = t.id AND a.deleted = 0),
                         (SELECT MAX(v.updated_at) FROM visibility_run v WHERE v.tenant_id = t.id AND v.deleted = 0)
                       ) last_activity
                FROM tenant t WHERE t.deleted = 0
                ORDER BY last_activity DESC NULLS LAST, t.created_at DESC
                LIMIT 8
                """, (rs, index) -> {
            long activeUsers = rs.getLong("active_user_count");
            java.sql.Timestamp activity = rs.getTimestamp("last_activity");
            String status = rs.getString("status");
            String state = !"ACTIVE".equalsIgnoreCase(status) ? "suspended"
                    : activeUsers == 0 || activity == null
                    || activity.toInstant().isBefore(java.time.Instant.now().minus(30, java.time.temporal.ChronoUnit.DAYS))
                    ? "at_risk" : "healthy";
            return new PlatformDashboardResponse.TenantHealth(
                    rs.getLong("id"), rs.getString("name"), status,
                    rs.getLong("user_count"), activeUsers, rs.getLong("article_count"),
                    rs.getLong("run_count"), activity == null ? null : activity.toInstant().toString(), state);
            });
        } catch (DataAccessException exception) {
            log.warn("Platform dashboard tenant health is temporarily unavailable", exception);
            health = List.of();
        }

        return new PlatformDashboardResponse(summary, growth, health, buildQueue(summary));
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

    private PlatformDashboardResponse.Summary emptySummary() {
        return new PlatformDashboardResponse.Summary(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L);
    }
}
