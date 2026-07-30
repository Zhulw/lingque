package com.lingque.geo.platform.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.platform.dto.PlatformArticleResponse;
import com.lingque.geo.platform.dto.PlatformArticleStatsResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * 平台管理员内容管理服务。
 * 参考主流厂商（阿里云、微信公众平台）设计，提供跨租户、跨用户的内容管理与概览能力。
 */
@Service
public class PlatformArticleService {

    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;

    public PlatformArticleService(JdbcTemplate jdbcTemplate, TenantGuard tenantGuard) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
    }

    /**
     * 获取平台级内容概览统计。
     */
    public PlatformArticleStatsResponse getStats() {
        tenantGuard.requirePlatformAdmin();

        String sql = """
            SELECT
                COUNT(*) FILTER (WHERE deleted = 0) AS total_articles,
                COUNT(*) FILTER (WHERE deleted = 0 AND publish_status = 'published') AS published,
                COUNT(*) FILTER (WHERE deleted = 0 AND review_status = 'pending') AS pending_review,
                COUNT(DISTINCT tenant_id) FILTER (WHERE deleted = 0) AS total_tenants,
                COUNT(DISTINCT author_id) FILTER (WHERE deleted = 0) AS total_authors,
                COUNT(*) FILTER (WHERE deleted = 0 AND created_at >= CURRENT_DATE) AS today_articles
            FROM article
            """;

        Map<String, Object> row = jdbcTemplate.queryForMap(sql);

        return new PlatformArticleStatsResponse(
            ((Number) row.getOrDefault("total_articles", 0L)).longValue(),
            ((Number) row.getOrDefault("published", 0L)).longValue(),
            ((Number) row.getOrDefault("pending_review", 0L)).longValue(),
            ((Number) row.getOrDefault("total_tenants", 0L)).longValue(),
            ((Number) row.getOrDefault("total_authors", 0L)).longValue(),
            ((Number) row.getOrDefault("today_articles", 0L)).longValue()
        );
    }

    /**
     * 跨租户查询文章列表，支持多维度筛选。
     */
    public List<PlatformArticleResponse> listArticles(
        String keyword, Long tenantId, Long authorId, String sourceType,
        String reviewStatus, String publishStatus, String status,
        int offset, int limit
    ) {
        tenantGuard.requirePlatformAdmin();

        StringBuilder sql = new StringBuilder("""
            SELECT a.id, a.tenant_id, a.author_id, a.title, a.content, a.summary,
                   a.content_type, a.source_type, a.status, a.review_status,
                   a.publish_status, a.quality_score, a.tags, a.keywords,
                   a.published_platform_count, a.created_at, a.updated_at,
                   t.name AS tenant_name, u.real_name AS author_name
            FROM article a
            LEFT JOIN tenant t ON t.id = a.tenant_id
            LEFT JOIN sys_user u ON u.id = a.author_id
            WHERE a.deleted = 0
            """);

        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (a.title ILIKE ? OR a.summary ILIKE ?)");
            String kw = "%" + keyword.trim() + "%";
            params.add(kw);
            params.add(kw);
        }
        if (tenantId != null) {
            sql.append(" AND a.tenant_id = ?");
            params.add(tenantId);
        }
        if (authorId != null) {
            sql.append(" AND a.author_id = ?");
            params.add(authorId);
        }
        if (sourceType != null && !sourceType.isBlank()) {
            sql.append(" AND a.source_type = ?");
            params.add(sourceType);
        }
        if (reviewStatus != null && !reviewStatus.isBlank()) {
            sql.append(" AND a.review_status = ?");
            params.add(reviewStatus);
        }
        if (publishStatus != null && !publishStatus.isBlank()) {
            sql.append(" AND a.publish_status = ?");
            params.add(publishStatus);
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND a.status = ?");
            params.add(status);
        }

        sql.append(" ORDER BY a.created_at DESC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        return jdbcTemplate.query(sql.toString(), ps -> {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
        }, (rs, rowNum) -> mapRow(rs));
    }

    /**
     * 查询文章总数（用于分页）。
     */
    public long countArticles(
        String keyword, Long tenantId, Long authorId, String sourceType,
        String reviewStatus, String publishStatus, String status
    ) {
        tenantGuard.requirePlatformAdmin();

        StringBuilder sql = new StringBuilder("""
            SELECT COUNT(*) FROM article a WHERE a.deleted = 0
            """);
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (a.title ILIKE ? OR a.summary ILIKE ?)");
            String kw = "%" + keyword.trim() + "%";
            params.add(kw);
            params.add(kw);
        }
        if (tenantId != null) {
            sql.append(" AND a.tenant_id = ?");
            params.add(tenantId);
        }
        if (authorId != null) {
            sql.append(" AND a.author_id = ?");
            params.add(authorId);
        }
        if (sourceType != null && !sourceType.isBlank()) {
            sql.append(" AND a.source_type = ?");
            params.add(sourceType);
        }
        if (reviewStatus != null && !reviewStatus.isBlank()) {
            sql.append(" AND a.review_status = ?");
            params.add(reviewStatus);
        }
        if (publishStatus != null && !publishStatus.isBlank()) {
            sql.append(" AND a.publish_status = ?");
            params.add(publishStatus);
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND a.status = ?");
            params.add(status);
        }

        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, params.toArray());
        return count != null ? count : 0L;
    }

    /**
     * 获取文章详情。
     */
    public PlatformArticleResponse getArticle(Long id) {
        tenantGuard.requirePlatformAdmin();

        String sql = """
            SELECT a.id, a.tenant_id, a.author_id, a.title, a.content, a.summary,
                   a.content_type, a.source_type, a.status, a.review_status,
                   a.publish_status, a.quality_score, a.tags, a.keywords,
                   a.published_platform_count, a.created_at, a.updated_at,
                   t.name AS tenant_name, u.real_name AS author_name
            FROM article a
            LEFT JOIN tenant t ON t.id = a.tenant_id
            LEFT JOIN sys_user u ON u.id = a.author_id
            WHERE a.id = ? AND a.deleted = 0
            """;

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> mapRow(rs), id);
    }

    /**
     * 审核文章（通过 or 驳回）。
     */
    @Transactional
    public void reviewArticle(Long id, String decision) {
        tenantGuard.requirePlatformAdmin();

        if (!"approved".equals(decision) && !"rejected".equals(decision)) {
            throw new BizException("审核决策无效，仅支持 approved 或 rejected");
        }

        int updated = jdbcTemplate.update(
            "UPDATE article SET review_status = ?, updated_at = NOW() WHERE id = ? AND deleted = 0",
            decision, id
        );
        if (updated == 0) {
            throw new BizException("文章不存在或已删除");
        }
    }

    /**
     * 批量审核文章。
     */
    @Transactional
    public int batchReview(List<Long> ids, String decision) {
        tenantGuard.requirePlatformAdmin();

        if (!"approved".equals(decision) && !"rejected".equals(decision)) {
            throw new BizException("审核决策无效，仅支持 approved 或 rejected");
        }
        if (ids == null || ids.isEmpty()) {
            throw new BizException("请选择至少一篇文章");
        }

        String placeholders = ids.stream().map(id -> "?").reduce((a, b) -> a + "," + b).orElse("");
        List<Object> params = new ArrayList<>();
        params.add(decision);
        params.addAll(ids);

        return jdbcTemplate.update(
            "UPDATE article SET review_status = ?, updated_at = NOW() WHERE id IN (" + placeholders + ") AND deleted = 0",
            params.toArray()
        );
    }

    /**
     * 更新文章状态（草稿/已发布/已归档）。
     */
    @Transactional
    public void updateArticleStatus(Long id, String status) {
        tenantGuard.requirePlatformAdmin();

        if (!"DRAFT".equals(status) && !"PUBLISHED".equals(status) && !"ARCHIVED".equals(status)) {
            throw new BizException("状态无效，仅支持 DRAFT、PUBLISHED 或 ARCHIVED");
        }

        int updated = jdbcTemplate.update(
            "UPDATE article SET status = ?, updated_at = NOW() WHERE id = ? AND deleted = 0",
            status, id
        );
        if (updated == 0) {
            throw new BizException("文章不存在或已删除");
        }
    }

    /**
     * 获取近7天内容趋势统计。
     */
    public List<Map<String, Object>> getDailyTrend() {
        tenantGuard.requirePlatformAdmin();

        String sql = """
            SELECT
                DATE(created_at) AS day,
                COUNT(*) AS count,
                COUNT(*) FILTER (WHERE review_status = 'pending') AS pending_count,
                COUNT(*) FILTER (WHERE review_status = 'approved') AS approved_count,
                COUNT(*) FILTER (WHERE review_status = 'rejected') AS rejected_count
            FROM article
            WHERE deleted = 0 AND created_at >= CURRENT_DATE - INTERVAL '7 days'
            GROUP BY DATE(created_at)
            ORDER BY day
            """;

        return jdbcTemplate.queryForList(sql);
    }

    /**
     * 获取来源分布统计。
     */
    public List<Map<String, Object>> getSourceDistribution() {
        tenantGuard.requirePlatformAdmin();

        String sql = """
            SELECT
                COALESCE(source_type, 'unknown') AS source_type,
                COUNT(*) AS count
            FROM article
            WHERE deleted = 0
            GROUP BY source_type
            ORDER BY count DESC
            """;

        return jdbcTemplate.queryForList(sql);
    }

    /**
     * 导出文章数据为 CSV 格式。
     */
    public String exportCsv(
        String keyword, Long tenantId, Long authorId, String sourceType,
        String reviewStatus, String publishStatus, String status
    ) {
        tenantGuard.requirePlatformAdmin();

        List<PlatformArticleResponse> articles = listArticles(
            keyword, tenantId, authorId, sourceType, reviewStatus,
            publishStatus, status, 0, 10000
        );

        StringBuilder sb = new StringBuilder();
        // BOM for Excel UTF-8 compatibility
        sb.append('\uFEFF');
        sb.append("ID,标题,所属租户,创建者,来源类型,内容类型,审核状态,发布状态,状态,质量分,标签,关键词,发布时间,更新时间\n");

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        for (PlatformArticleResponse a : articles) {
            StringJoiner row = new StringJoiner(",");
            row.add(String.valueOf(a.id()));
            row.add(csvEscape(a.title()));
            row.add(csvEscape(a.tenantName()));
            row.add(csvEscape(a.authorName()));
            row.add(csvEscape(sourceLabel(a.sourceType())));
            row.add(csvEscape(a.contentType()));
            row.add(csvEscape(reviewLabel(a.reviewStatus())));
            row.add(csvEscape(a.publishStatus()));
            row.add(csvEscape(a.status()));
            row.add(a.qualityScore() != null ? String.format("%.1f", a.qualityScore()) : "");
            row.add(csvEscape(a.tags()));
            row.add(csvEscape(a.keywords()));
            row.add(a.createdAt() != null ? a.createdAt().format(fmt) : "");
            row.add(a.updatedAt() != null ? a.updatedAt().format(fmt) : "");
            sb.append(row).append('\n');
        }

        return sb.toString();
    }

    private static String csvEscape(String val) {
        if (val == null) return "";
        String escaped = val.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    private static String sourceLabel(String v) {
        return switch (v == null ? "" : v) {
            case "ai" -> "AI生成";
            case "manual" -> "人工撰写";
            case "crawler" -> "AI收录";
            case "upload" -> "上传导入";
            default -> v == null ? "" : v;
        };
    }

    private static String reviewLabel(String v) {
        return switch (v == null ? "" : v) {
            case "not_submitted" -> "未提交";
            case "pending" -> "待审核";
            case "approved" -> "已通过";
            case "rejected" -> "已驳回";
            default -> v == null ? "" : v;
        };
    }

    private PlatformArticleResponse mapRow(ResultSet rs) throws java.sql.SQLException {
        return new PlatformArticleResponse(
            rs.getLong("id"),
            rs.getLong("tenant_id"),
            rs.getString("tenant_name"),
            rs.getLong("author_id"),
            rs.getString("author_name"),
            rs.getString("title"),
            rs.getString("content"),
            rs.getString("summary"),
            rs.getString("content_type"),
            rs.getString("source_type"),
            rs.getString("status"),
            rs.getString("review_status"),
            rs.getString("publish_status"),
            rs.getDouble("quality_score"),
            rs.getString("tags"),
            rs.getString("keywords"),
            rs.getInt("published_platform_count"),
            rs.getObject("created_at", OffsetDateTime.class),
            rs.getObject("updated_at", OffsetDateTime.class)
        );
    }
}
