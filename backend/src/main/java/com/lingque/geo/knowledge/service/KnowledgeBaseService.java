package com.lingque.geo.knowledge.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.knowledge.dto.KnowledgeDtos.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class KnowledgeBaseService {

    private final JdbcTemplate jdbcTemplate;

    public KnowledgeBaseService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public BrandKnowledgeSummaryResponse brandSummary() {
        Long tenantId = requireTenantId();

        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT category, COUNT(*) AS count
                FROM brand_knowledge_item
                WHERE tenant_id = ? AND deleted = 0 AND status = 'active'
                GROUP BY category
                """, tenantId);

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

        return new BrandKnowledgeSummaryResponse(
                total, company, product, cases, proof, faq, term,
                Math.min(completeness, 100),
                counts
        );
    }

    public List<BrandKnowledgeItemResponse> listBrandItems(String category, String keyword, String status) {
        Long tenantId = requireTenantId();

        StringBuilder sql = new StringBuilder("""
                SELECT i.id, i.tenant_id, i.brand_profile_id, i.category, i.title, i.content,
                       i.source_type, i.source_name, i.source_url, i.tags, i.confidence_score,
                       i.status, i.sort_order, i.version, i.citation_count,
                       (SELECT COUNT(*)
                          FROM brand_knowledge_asset_relation r
                         WHERE r.tenant_id = i.tenant_id
                           AND r.knowledge_item_id = i.id
                           AND r.deleted = FALSE) AS evidence_count,
                       i.created_at, i.updated_at
                FROM brand_knowledge_item i
                WHERE i.tenant_id = ? AND i.deleted = 0
                """);
        List<Object> params = new ArrayList<>();
        params.add(tenantId);

        if (StringUtils.hasText(category)) {
            sql.append(" AND i.category = ?");
            params.add(category.trim());
        }
        if (StringUtils.hasText(status)) {
            sql.append(" AND i.status = ?");
            params.add(status.trim());
        }
        if (StringUtils.hasText(keyword)) {
            sql.append(" AND (i.title ILIKE ? OR i.content ILIKE ?)");
            params.add("%" + keyword.trim() + "%");
            params.add("%" + keyword.trim() + "%");
        }

        sql.append(" ORDER BY i.sort_order ASC, i.updated_at DESC LIMIT 200");

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new BrandKnowledgeItemResponse(
                String.valueOf(rs.getLong("id")),
                String.valueOf(rs.getLong("tenant_id")),
                rs.getObject("brand_profile_id") == null ? null : String.valueOf(rs.getLong("brand_profile_id")),
                rs.getString("category"),
                rs.getString("title"),
                rs.getString("content"),
                rs.getString("source_type"),
                rs.getString("source_name"),
                rs.getString("source_url"),
                rs.getString("tags"),
                rs.getBigDecimal("confidence_score"),
                rs.getString("status"),
                rs.getInt("sort_order"),
                rs.getInt("version"),
                rs.getLong("citation_count"),
                rs.getLong("evidence_count"),
                String.valueOf(rs.getObject("created_at")),
                String.valueOf(rs.getObject("updated_at"))
        ), params.toArray());
    }

    public BrandKnowledgeItemResponse createBrandItem(BrandKnowledgeItemRequest request) {
        Long tenantId = requireTenantId();
        Long userId = UserContext.getUserId();

        if (!StringUtils.hasText(request.title()) || !StringUtils.hasText(request.content())) {
            throw new BizException("知识标题和内容不能为空");
        }

        Long id = IdWorker.getId();
        Long brandProfileId = parseNullableLong(request.brandProfileId());

        jdbcTemplate.update("""
                INSERT INTO brand_knowledge_item (
                    id, tenant_id, brand_profile_id, category, title, content,
                    source_type, source_name, source_url, tags, confidence_score, status, sort_order,
                    governance_status, owner_user_id, deleted, created_by, created_at, updated_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'unreviewed', ?, 0, ?, NOW(), NOW())
                """,
                id,
                tenantId,
                brandProfileId,
                normalize(request.category(), "company"),
                request.title().trim(),
                request.content().trim(),
                normalize(request.sourceType(), "manual"),
                optional(request.sourceName(), 255, "来源名称"),
                normalizeSourceUrl(request.sourceUrl()),
                optional(request.tags(), 500, "事实标签"),
                request.confidenceScore() != null ? request.confidenceScore() : BigDecimal.valueOf(80),
                normalize(request.status(), "active"),
                request.sortOrder() != null ? request.sortOrder() : 0,
                userId,
                userId
        );

        return getBrandItem(String.valueOf(id));
    }

    public BrandKnowledgeItemResponse updateBrandItem(String idText, BrandKnowledgeItemRequest request) {
        Long tenantId = requireTenantId();
        Long id = parseRequiredLong(idText, "知识项ID格式不正确");

        jdbcTemplate.update("""
                UPDATE brand_knowledge_item
                SET brand_profile_id = ?,
                    category = ?,
                    title = ?,
                    content = ?,
                    source_type = ?,
                    source_name = ?,
                    source_url = ?,
                    tags = ?,
                    confidence_score = ?,
                    status = ?,
                    sort_order = ?,
                    governance_status = 'unreviewed',
                    verified_by = NULL,
                    verified_at = NULL,
                    review_due_at = NULL,
                    version = version + 1,
                    updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """,
                parseNullableLong(request.brandProfileId()),
                normalize(request.category(), "company"),
                required(request.title(), "知识标题不能为空"),
                required(request.content(), "知识内容不能为空"),
                normalize(request.sourceType(), "manual"),
                optional(request.sourceName(), 255, "来源名称"),
                normalizeSourceUrl(request.sourceUrl()),
                optional(request.tags(), 500, "事实标签"),
                request.confidenceScore() != null ? request.confidenceScore() : BigDecimal.valueOf(80),
                normalize(request.status(), "active"),
                request.sortOrder() != null ? request.sortOrder() : 0,
                id,
                tenantId
        );

        return getBrandItem(idText);
    }

    public void deleteBrandItem(String idText) {
        Long tenantId = requireTenantId();
        Long id = parseRequiredLong(idText, "知识项ID格式不正确");
        jdbcTemplate.update("""
                UPDATE brand_knowledge_item
                SET deleted = 1, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, id, tenantId);
    }

    public BrandKnowledgeItemResponse getBrandItem(String idText) {
        Long tenantId = requireTenantId();
        Long id = parseRequiredLong(idText, "知识项ID格式不正确");

        List<BrandKnowledgeItemResponse> rows = jdbcTemplate.query("""
                SELECT i.id, i.tenant_id, i.brand_profile_id, i.category, i.title, i.content,
                       i.source_type, i.source_name, i.source_url, i.tags, i.confidence_score,
                       i.status, i.sort_order, i.version, i.citation_count,
                       (SELECT COUNT(*)
                          FROM brand_knowledge_asset_relation r
                         WHERE r.tenant_id = i.tenant_id
                           AND r.knowledge_item_id = i.id
                           AND r.deleted = FALSE) AS evidence_count,
                       i.created_at, i.updated_at
                FROM brand_knowledge_item i
                WHERE i.id = ? AND i.tenant_id = ? AND i.deleted = 0
                """, (rs, rowNum) -> new BrandKnowledgeItemResponse(
                String.valueOf(rs.getLong("id")),
                String.valueOf(rs.getLong("tenant_id")),
                rs.getObject("brand_profile_id") == null ? null : String.valueOf(rs.getLong("brand_profile_id")),
                rs.getString("category"),
                rs.getString("title"),
                rs.getString("content"),
                rs.getString("source_type"),
                rs.getString("source_name"),
                rs.getString("source_url"),
                rs.getString("tags"),
                rs.getBigDecimal("confidence_score"),
                rs.getString("status"),
                rs.getInt("sort_order"),
                rs.getInt("version"),
                rs.getLong("citation_count"),
                rs.getLong("evidence_count"),
                String.valueOf(rs.getObject("created_at")),
                String.valueOf(rs.getObject("updated_at"))
        ), id, tenantId);

        if (rows.isEmpty()) {
            throw new BizException("知识项不存在");
        }
        return rows.get(0);
    }




    private Long requireTenantId() {
        Long tenantId = UserContext.getTenantId();
        if (tenantId == null) {
            throw new BizException("未获取到租户信息");
        }
        return tenantId;
    }

    private String required(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new BizException(message);
        }
        return value.trim();
    }

    private String normalize(String value, String fallback) {
        return StringUtils.hasText(value) ? value.trim() : fallback;
    }

    private String optional(String value, int maxLength, String label) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BizException(label + "不能超过" + maxLength + "个字符");
        }
        return normalized;
    }

    private String normalizeSourceUrl(String value) {
        String normalized = optional(value, 1000, "来源链接");
        if (normalized == null) {
            return null;
        }
        try {
            java.net.URI uri = java.net.URI.create(normalized);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(java.util.Locale.ROOT);
            if (!("http".equals(scheme) || "https".equals(scheme)) || !StringUtils.hasText(uri.getHost())) {
                throw new IllegalArgumentException("unsupported source URL");
            }
            return uri.toASCIIString();
        } catch (IllegalArgumentException error) {
            throw new BizException("来源链接必须是有效的 http 或 https 地址");
        }
    }

    private Long parseNullableLong(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return parseRequiredLong(value, "ID格式不正确");
    }

    private Long parseRequiredLong(String value, String message) {
        try {
            return Long.valueOf(value);
        } catch (Exception e) {
            throw new BizException(message);
        }
    }
}
