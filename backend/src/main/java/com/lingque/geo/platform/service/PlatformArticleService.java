package com.lingque.geo.platform.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.platform.dto.PlatformArticleResponse;
import com.lingque.geo.platform.dto.PlatformArticleStatsResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
