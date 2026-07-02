package com.lingque.geo.knowledge.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.knowledge.dto.KnowledgeDtos.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
                SELECT id, tenant_id, brand_profile_id, category, title, content,
                       source_type, source_name, confidence_score, status, sort_order,
                       created_at, updated_at
                FROM brand_knowledge_item
                WHERE tenant_id = ? AND deleted = 0
                """);
        List<Object> params = new ArrayList<>();
        params.add(tenantId);

        if (StringUtils.hasText(category)) {
            sql.append(" AND category = ?");
            params.add(category.trim());
        }
        if (StringUtils.hasText(status)) {
            sql.append(" AND status = ?");
            params.add(status.trim());
        }
        if (StringUtils.hasText(keyword)) {
            sql.append(" AND (title ILIKE ? OR content ILIKE ?)");
            params.add("%" + keyword.trim() + "%");
            params.add("%" + keyword.trim() + "%");
        }

        sql.append(" ORDER BY sort_order ASC, updated_at DESC LIMIT 200");

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new BrandKnowledgeItemResponse(
                String.valueOf(rs.getLong("id")),
                String.valueOf(rs.getLong("tenant_id")),
                rs.getObject("brand_profile_id") == null ? null : String.valueOf(rs.getLong("brand_profile_id")),
                rs.getString("category"),
                rs.getString("title"),
                rs.getString("content"),
                rs.getString("source_type"),
                rs.getString("source_name"),
                rs.getBigDecimal("confidence_score"),
                rs.getString("status"),
                rs.getInt("sort_order"),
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
                    source_type, source_name, confidence_score, status, sort_order,
                    deleted, created_by, created_at, updated_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, NOW(), NOW())
                """,
                id,
                tenantId,
                brandProfileId,
                normalize(request.category(), "company"),
                request.title().trim(),
                request.content().trim(),
                normalize(request.sourceType(), "manual"),
                request.sourceName(),
                request.confidenceScore() != null ? request.confidenceScore() : BigDecimal.valueOf(80),
                normalize(request.status(), "active"),
                request.sortOrder() != null ? request.sortOrder() : 0,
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
                    confidence_score = ?,
                    status = ?,
                    sort_order = ?,
                    updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """,
                parseNullableLong(request.brandProfileId()),
                normalize(request.category(), "company"),
                required(request.title(), "知识标题不能为空"),
                required(request.content(), "知识内容不能为空"),
                normalize(request.sourceType(), "manual"),
                request.sourceName(),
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

    private BrandKnowledgeItemResponse getBrandItem(String idText) {
        Long tenantId = requireTenantId();
        Long id = parseRequiredLong(idText, "知识项ID格式不正确");

        List<BrandKnowledgeItemResponse> rows = jdbcTemplate.query("""
                SELECT id, tenant_id, brand_profile_id, category, title, content,
                       source_type, source_name, confidence_score, status, sort_order,
                       created_at, updated_at
                FROM brand_knowledge_item
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, (rs, rowNum) -> new BrandKnowledgeItemResponse(
                String.valueOf(rs.getLong("id")),
                String.valueOf(rs.getLong("tenant_id")),
                rs.getObject("brand_profile_id") == null ? null : String.valueOf(rs.getLong("brand_profile_id")),
                rs.getString("category"),
                rs.getString("title"),
                rs.getString("content"),
                rs.getString("source_type"),
                rs.getString("source_name"),
                rs.getBigDecimal("confidence_score"),
                rs.getString("status"),
                rs.getInt("sort_order"),
                String.valueOf(rs.getObject("created_at")),
                String.valueOf(rs.getObject("updated_at"))
        ), id, tenantId);

        if (rows.isEmpty()) {
            throw new BizException("知识项不存在");
        }
        return rows.get(0);
    }


    public List<BrandKnowledgeAssetResponse> listBrandAssets(String brandProfileIdText, String knowledgeItemIdText, String assetType) {
        Long tenantId = requireTenantId();

        StringBuilder sql = new StringBuilder("""
                SELECT
                    a.id, a.tenant_id, a.brand_profile_id, a.knowledge_item_id, a.file_id,
                    a.asset_type, a.asset_role, a.title, a.description, a.sort_order,
                    f.file_name, f.original_name, f.file_url, f.file_size, f.file_type, f.mime_type, f.storage_type, f.thumbnail_url, f.thumbnail_status, f.thumbnail_width, f.thumbnail_height, f.thumbnail_size,
                    a.created_at, a.updated_at
                FROM brand_knowledge_asset a
                JOIN file_record f ON f.id = a.file_id AND f.tenant_id = a.tenant_id AND f.deleted = 0
                WHERE a.tenant_id = ? AND a.deleted = 0
                """);

        List<Object> params = new ArrayList<>();
        params.add(tenantId);

        Long brandProfileId = parseNullableLong(brandProfileIdText);
        if (brandProfileId != null) {
            sql.append(" AND a.brand_profile_id = ?");
            params.add(brandProfileId);
        }

        Long knowledgeItemId = parseNullableLong(knowledgeItemIdText);
        if (knowledgeItemId != null) {
            sql.append(" AND a.knowledge_item_id = ?");
            params.add(knowledgeItemId);
        }

        if (StringUtils.hasText(assetType)) {
            sql.append(" AND a.asset_type = ?");
            params.add(assetType.trim());
        }

        sql.append(" ORDER BY a.sort_order ASC, a.updated_at DESC LIMIT 200");

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new BrandKnowledgeAssetResponse(
                String.valueOf(rs.getLong("id")),
                String.valueOf(rs.getLong("tenant_id")),
                rs.getObject("brand_profile_id") == null ? null : String.valueOf(rs.getLong("brand_profile_id")),
                rs.getObject("knowledge_item_id") == null ? null : String.valueOf(rs.getLong("knowledge_item_id")),
                String.valueOf(rs.getLong("file_id")),
                rs.getString("asset_type"),
                rs.getString("asset_role"),
                rs.getString("title"),
                rs.getString("description"),
                rs.getInt("sort_order"),
                rs.getString("file_name"),
                rs.getString("original_name"),
                rs.getString("file_url"),
                rs.getLong("file_size"),
                rs.getString("file_type"),
                rs.getString("mime_type"),
                rs.getString("storage_type"),
                rs.getString("thumbnail_url"),
                rs.getString("thumbnail_status"),
                rs.getObject("thumbnail_width") == null ? null : rs.getInt("thumbnail_width"),
                rs.getObject("thumbnail_height") == null ? null : rs.getInt("thumbnail_height"),
                rs.getObject("thumbnail_size") == null ? null : rs.getLong("thumbnail_size"),
                String.valueOf(rs.getObject("created_at")),
                String.valueOf(rs.getObject("updated_at"))
        ), params.toArray());
    }

    public BrandKnowledgeAssetResponse createBrandAsset(BrandKnowledgeAssetRequest request) {
        Long tenantId = requireTenantId();
        Long userId = UserContext.getUserId();

        Long fileId = parseRequiredLong(request.fileId(), "文件ID格式不正确");
        validateFileForTenant(tenantId, fileId);

        Long brandProfileId = parseNullableLong(request.brandProfileId());
        if (brandProfileId != null) {
            validateBrandProfileForTenant(tenantId, brandProfileId);
        }

        Long knowledgeItemId = parseNullableLong(request.knowledgeItemId());
        if (knowledgeItemId != null) {
            validateKnowledgeItemForTenant(tenantId, knowledgeItemId);
        }

        Long id = IdWorker.getId();

        jdbcTemplate.update("""
                INSERT INTO brand_knowledge_asset (
                    id, tenant_id, brand_profile_id, knowledge_item_id, file_id,
                    asset_type, asset_role, title, description, sort_order,
                    deleted, created_by, created_at, updated_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, NOW(), NOW())
                """,
                id,
                tenantId,
                brandProfileId,
                knowledgeItemId,
                fileId,
                normalize(request.assetType(), "document"),
                normalize(request.assetRole(), "source_material"),
                request.title(),
                request.description(),
                request.sortOrder() != null ? request.sortOrder() : 0,
                userId
        );

        return getBrandAsset(String.valueOf(id));
    }

    public void deleteBrandAsset(String idText) {
        Long tenantId = requireTenantId();
        Long id = parseRequiredLong(idText, "资料资产ID格式不正确");

        jdbcTemplate.update("""
                UPDATE brand_knowledge_asset
                SET deleted = 1, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, id, tenantId);
    }


    public List<BrandKnowledgeAssetRelationResponse> listAssetRelations(String assetIdText) {
        Long tenantId = requireTenantId();
        Long assetId = parseRequiredLong(assetIdText, "资料资产ID格式不正确");
        getAssetBrandProfileIdForTenant(tenantId, assetId);

        return queryAssetRelations(" AND r.asset_id = ?", tenantId, assetId);
    }

    public List<BrandKnowledgeAssetRelationResponse> listItemRelations(String knowledgeItemIdText) {
        Long tenantId = requireTenantId();
        Long knowledgeItemId = parseRequiredLong(knowledgeItemIdText, "知识项ID格式不正确");
        getKnowledgeItemBrandProfileIdForTenant(tenantId, knowledgeItemId);

        return queryAssetRelations(" AND r.knowledge_item_id = ?", tenantId, knowledgeItemId);
    }

    public BrandKnowledgeAssetRelationResponse createAssetRelation(BrandKnowledgeAssetRelationRequest request) {
        Long tenantId = requireTenantId();
        Long userId = UserContext.getUserId();

        Long assetId = parseRequiredLong(request.assetId(), "资料资产ID格式不正确");
        Long knowledgeItemId = parseRequiredLong(request.knowledgeItemId(), "知识项ID格式不正确");

        Long assetBrandProfileId = getAssetBrandProfileIdForTenant(tenantId, assetId);
        Long itemBrandProfileId = getKnowledgeItemBrandProfileIdForTenant(tenantId, knowledgeItemId);

        Long requestBrandProfileId = parseNullableLong(request.brandProfileId());
        Long relationBrandProfileId = requestBrandProfileId != null
                ? requestBrandProfileId
                : assetBrandProfileId != null ? assetBrandProfileId : itemBrandProfileId;

        if (relationBrandProfileId != null) {
            validateBrandProfileForTenant(tenantId, relationBrandProfileId);
        }

        if (assetBrandProfileId != null && relationBrandProfileId != null && !assetBrandProfileId.equals(relationBrandProfileId)) {
            throw new BizException("资料资产和品牌档案不匹配");
        }

        if (itemBrandProfileId != null && relationBrandProfileId != null && !itemBrandProfileId.equals(relationBrandProfileId)) {
            throw new BizException("知识项和品牌档案不匹配");
        }

        Long exists = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM brand_knowledge_asset_relation
                WHERE tenant_id = ? AND asset_id = ? AND knowledge_item_id = ? AND deleted = FALSE
                """, Long.class, tenantId, assetId, knowledgeItemId);

        if (exists != null && exists > 0) {
            throw new BizException("该资料已关联此知识项");
        }

        Long id = IdWorker.getId();

        jdbcTemplate.update("""
                INSERT INTO brand_knowledge_asset_relation (
                    id, tenant_id, brand_profile_id, asset_id, knowledge_item_id,
                    relation_type, evidence_strength, quote_text, page_no, remark,
                    deleted, created_by, created_at, updated_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, FALSE, ?, NOW(), NOW())
                """,
                id,
                tenantId,
                relationBrandProfileId,
                assetId,
                knowledgeItemId,
                normalize(request.relationType(), "evidence"),
                normalizeEvidenceStrength(request.evidenceStrength()),
                request.quoteText(),
                request.pageNo(),
                request.remark(),
                userId
        );

        return getAssetRelation(String.valueOf(id));
    }

    public void deleteAssetRelation(String idText) {
        Long tenantId = requireTenantId();
        Long id = parseRequiredLong(idText, "关联关系ID格式不正确");

        jdbcTemplate.update("""
                UPDATE brand_knowledge_asset_relation
                SET deleted = TRUE, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = FALSE
                """, id, tenantId);
    }

    private BrandKnowledgeAssetRelationResponse getAssetRelation(String idText) {
        Long tenantId = requireTenantId();
        Long id = parseRequiredLong(idText, "关联关系ID格式不正确");

        List<BrandKnowledgeAssetRelationResponse> rows = jdbcTemplate.query(baseAssetRelationSql() + " AND r.id = ? ORDER BY r.updated_at DESC LIMIT 1",
                (rs, rowNum) -> mapAssetRelation(rs),
                tenantId,
                id
        );

        if (rows.isEmpty()) {
            throw new BizException("关联关系不存在");
        }

        return rows.get(0);
    }

    private List<BrandKnowledgeAssetRelationResponse> queryAssetRelations(String conditionSql, Long tenantId, Long id) {
        return jdbcTemplate.query(baseAssetRelationSql() + conditionSql + " ORDER BY r.updated_at DESC LIMIT 200",
                (rs, rowNum) -> mapAssetRelation(rs),
                tenantId,
                id
        );
    }

    private String baseAssetRelationSql() {
        return """
                SELECT
                    r.id,
                    r.tenant_id,
                    r.brand_profile_id,
                    r.asset_id,
                    r.knowledge_item_id,
                    r.relation_type,
                    r.evidence_strength,
                    r.quote_text,
                    r.page_no,
                    r.remark,
                    a.title AS asset_title,
                    a.asset_type,
                    f.file_name,
                    f.original_name,
                    f.file_url,
                    f.file_size,
                    f.file_type,
                    i.title AS knowledge_title,
                    i.category AS knowledge_category,
                    r.created_at,
                    r.updated_at
                FROM brand_knowledge_asset_relation r
                JOIN brand_knowledge_asset a
                  ON a.id = r.asset_id AND a.tenant_id = r.tenant_id AND a.deleted = 0
                JOIN file_record f
                  ON f.id = a.file_id AND f.tenant_id = r.tenant_id AND f.deleted = 0
                JOIN brand_knowledge_item i
                  ON i.id = r.knowledge_item_id AND i.tenant_id = r.tenant_id AND i.deleted = 0
                WHERE r.tenant_id = ? AND r.deleted = FALSE
                """;
    }

    private BrandKnowledgeAssetRelationResponse mapAssetRelation(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new BrandKnowledgeAssetRelationResponse(
                String.valueOf(rs.getLong("id")),
                String.valueOf(rs.getLong("tenant_id")),
                rs.getObject("brand_profile_id") == null ? null : String.valueOf(rs.getLong("brand_profile_id")),
                String.valueOf(rs.getLong("asset_id")),
                String.valueOf(rs.getLong("knowledge_item_id")),
                rs.getString("relation_type"),
                rs.getInt("evidence_strength"),
                rs.getString("quote_text"),
                rs.getObject("page_no") == null ? null : rs.getInt("page_no"),
                rs.getString("remark"),
                rs.getString("asset_title"),
                rs.getString("asset_type"),
                rs.getString("file_name"),
                rs.getString("original_name"),
                rs.getString("file_url"),
                rs.getLong("file_size"),
                rs.getString("file_type"),
                rs.getString("knowledge_title"),
                rs.getString("knowledge_category"),
                String.valueOf(rs.getObject("created_at")),
                String.valueOf(rs.getObject("updated_at"))
        );
    }

    private Long getAssetBrandProfileIdForTenant(Long tenantId, Long assetId) {
        List<Long> rows = jdbcTemplate.query("""
                SELECT brand_profile_id
                FROM brand_knowledge_asset
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, (rs, rowNum) -> {
                    Object value = rs.getObject("brand_profile_id");
                    return value == null ? null : ((Number) value).longValue();
                }, assetId, tenantId);

        if (rows.isEmpty()) {
            throw new BizException("资料资产不存在");
        }

        return rows.get(0);
    }

    private Long getKnowledgeItemBrandProfileIdForTenant(Long tenantId, Long knowledgeItemId) {
        List<Long> rows = jdbcTemplate.query("""
                SELECT brand_profile_id
                FROM brand_knowledge_item
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, (rs, rowNum) -> {
                    Object value = rs.getObject("brand_profile_id");
                    return value == null ? null : ((Number) value).longValue();
                }, knowledgeItemId, tenantId);

        if (rows.isEmpty()) {
            throw new BizException("知识项不存在");
        }

        return rows.get(0);
    }

    private int normalizeEvidenceStrength(Integer value) {
        if (value == null) {
            return 3;
        }
        return Math.max(1, Math.min(5, value));
    }

    private BrandKnowledgeAssetResponse getBrandAsset(String idText) {
        Long tenantId = requireTenantId();
        Long id = parseRequiredLong(idText, "资料资产ID格式不正确");

        List<BrandKnowledgeAssetResponse> rows = jdbcTemplate.query("""
                SELECT
                    a.id, a.tenant_id, a.brand_profile_id, a.knowledge_item_id, a.file_id,
                    a.asset_type, a.asset_role, a.title, a.description, a.sort_order,
                    f.file_name, f.original_name, f.file_url, f.file_size, f.file_type, f.mime_type, f.storage_type, f.thumbnail_url, f.thumbnail_status, f.thumbnail_width, f.thumbnail_height, f.thumbnail_size,
                    a.created_at, a.updated_at
                FROM brand_knowledge_asset a
                JOIN file_record f ON f.id = a.file_id AND f.tenant_id = a.tenant_id AND f.deleted = 0
                WHERE a.id = ? AND a.tenant_id = ? AND a.deleted = 0
                """, (rs, rowNum) -> new BrandKnowledgeAssetResponse(
                String.valueOf(rs.getLong("id")),
                String.valueOf(rs.getLong("tenant_id")),
                rs.getObject("brand_profile_id") == null ? null : String.valueOf(rs.getLong("brand_profile_id")),
                rs.getObject("knowledge_item_id") == null ? null : String.valueOf(rs.getLong("knowledge_item_id")),
                String.valueOf(rs.getLong("file_id")),
                rs.getString("asset_type"),
                rs.getString("asset_role"),
                rs.getString("title"),
                rs.getString("description"),
                rs.getInt("sort_order"),
                rs.getString("file_name"),
                rs.getString("original_name"),
                rs.getString("file_url"),
                rs.getLong("file_size"),
                rs.getString("file_type"),
                rs.getString("mime_type"),
                rs.getString("storage_type"),
                rs.getString("thumbnail_url"),
                rs.getString("thumbnail_status"),
                rs.getObject("thumbnail_width") == null ? null : rs.getInt("thumbnail_width"),
                rs.getObject("thumbnail_height") == null ? null : rs.getInt("thumbnail_height"),
                rs.getObject("thumbnail_size") == null ? null : rs.getLong("thumbnail_size"),
                String.valueOf(rs.getObject("created_at")),
                String.valueOf(rs.getObject("updated_at"))
        ), id, tenantId);

        if (rows.isEmpty()) {
            throw new BizException("资料资产不存在");
        }

        return rows.get(0);
    }

    private void validateFileForTenant(Long tenantId, Long fileId) {
        Long count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM file_record
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, Long.class, fileId, tenantId);

        if (count == null || count == 0) {
            throw new BizException("文件不存在");
        }
    }

    private void validateBrandProfileForTenant(Long tenantId, Long brandProfileId) {
        Long count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM brand_profile
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, Long.class, brandProfileId, tenantId);

        if (count == null || count == 0) {
            throw new BizException("品牌档案不存在");
        }
    }

    private void validateKnowledgeItemForTenant(Long tenantId, Long knowledgeItemId) {
        Long count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM brand_knowledge_item
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, Long.class, knowledgeItemId, tenantId);

        if (count == null || count == 0) {
            throw new BizException("知识项不存在");
        }
    }


    public KeywordQuestionSummaryResponse keywordSummary() {
        Long tenantId = requireTenantId();

        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT COALESCE(keyword_type, item_type) AS type, COUNT(*) AS count
                FROM keyword_question_item
                WHERE tenant_id = ? AND deleted = 0 AND status = 'active'
                GROUP BY COALESCE(keyword_type, item_type)
                """, tenantId);

        Map<String, Long> counts = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            counts.put(String.valueOf(row.get("type")), ((Number) row.get("count")).longValue());
        }

        long question = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM keyword_question_item
                WHERE tenant_id = ? AND deleted = 0 AND status = 'active' AND item_type = 'question'
                """, Long.class, tenantId);

        long total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM keyword_question_item
                WHERE tenant_id = ? AND deleted = 0 AND status = 'active'
                """, Long.class, tenantId);

        List<String> clusters = jdbcTemplate.query("""
                SELECT cluster_name
                FROM keyword_question_item
                WHERE tenant_id = ? AND deleted = 0 AND status = 'active'
                  AND cluster_name IS NOT NULL AND cluster_name <> ''
                GROUP BY cluster_name
                ORDER BY COUNT(*) DESC
                LIMIT 10
                """, (rs, rowNum) -> rs.getString("cluster_name"), tenantId);

        return new KeywordQuestionSummaryResponse(
                total,
                counts.getOrDefault("core", 0L),
                counts.getOrDefault("long_tail", 0L),
                question,
                clusters.size(),
                counts,
                clusters
        );
    }

    public List<KeywordQuestionItemResponse> listKeywordItems(String itemType, String keywordType, String keyword, String status) {
        Long tenantId = requireTenantId();

        StringBuilder sql = new StringBuilder("""
                SELECT id, tenant_id, brand_profile_id, item_type, keyword_type, question_type,
                       text, normalized_text, intent, cluster_name, scenario, priority, search_volume,
                       competition, trend, status, source_type,
                       use_for_generation, use_for_diagnosis, use_for_recheck, expect_brand_mention,
                       source_template_id, remark, created_at, updated_at
                FROM keyword_question_item
                WHERE tenant_id = ? AND deleted = 0
                """);
        List<Object> params = new ArrayList<>();
        params.add(tenantId);

        if (StringUtils.hasText(itemType)) {
            sql.append(" AND item_type = ?");
            params.add(itemType.trim());
        }
        if (StringUtils.hasText(keywordType)) {
            sql.append(" AND keyword_type = ?");
            params.add(keywordType.trim());
        }
        if (StringUtils.hasText(status)) {
            sql.append(" AND status = ?");
            params.add(status.trim());
        }
        if (StringUtils.hasText(keyword)) {
            sql.append(" AND text ILIKE ?");
            params.add("%" + keyword.trim() + "%");
        }

        sql.append(" ORDER BY priority ASC, updated_at DESC LIMIT 300");

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> mapKeywordItem(rs), params.toArray());
    }

    public KeywordQuestionItemResponse createKeywordItem(KeywordQuestionItemRequest request) {
        Long tenantId = requireTenantId();
        Long userId = UserContext.getUserId();

        if (!StringUtils.hasText(request.text())) {
            throw new BizException("关键词或问题不能为空");
        }

        Long brandProfileId = parseNullableLong(request.brandProfileId());
        Long sourceTemplateId = parseNullableLong(request.sourceTemplateId());
        Long id = IdWorker.getId();

        jdbcTemplate.update("""
                INSERT INTO keyword_question_item (
                    id, tenant_id, brand_profile_id, item_type, keyword_type, question_type,
                    text, normalized_text, intent, cluster_name, scenario, priority,
                    search_volume, competition, trend, status, source_type,
                    use_for_generation, use_for_diagnosis, use_for_recheck, expect_brand_mention,
                    source_template_id, remark, deleted, created_by, created_at, updated_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, NOW(), NOW())
                """,
                id,
                tenantId,
                brandProfileId,
                normalize(request.itemType(), "keyword"),
                request.keywordType(),
                request.questionType(),
                request.text().trim(),
                StringUtils.hasText(request.normalizedText()) ? request.normalizedText().trim().toLowerCase() : request.text().trim().toLowerCase(),
                request.intent(),
                request.clusterName(),
                request.scenario(),
                request.priority() != null ? request.priority() : 3,
                request.searchVolume() != null ? request.searchVolume() : 0L,
                request.competition(),
                request.trend(),
                normalize(request.status(), "active"),
                normalize(request.sourceType(), "manual"),
                request.useForGeneration() != null ? request.useForGeneration() : true,
                request.useForDiagnosis() != null ? request.useForDiagnosis() : true,
                request.useForRecheck() != null ? request.useForRecheck() : true,
                request.expectBrandMention() != null ? request.expectBrandMention() : false,
                sourceTemplateId,
                request.remark(),
                userId
        );

        return getKeywordItem(String.valueOf(id));
    }

    public KeywordQuestionItemResponse updateKeywordItem(String idText, KeywordQuestionItemRequest request) {
        Long tenantId = requireTenantId();
        Long id = parseRequiredLong(idText, "关键词问题ID格式不正确");
        Long brandProfileId = parseNullableLong(request.brandProfileId());
        Long sourceTemplateId = parseNullableLong(request.sourceTemplateId());

        jdbcTemplate.update("""
                UPDATE keyword_question_item
                SET brand_profile_id = ?,
                    item_type = ?,
                    keyword_type = ?,
                    question_type = ?,
                    text = ?,
                    normalized_text = ?,
                    intent = ?,
                    cluster_name = ?,
                    scenario = ?,
                    priority = ?,
                    search_volume = ?,
                    competition = ?,
                    trend = ?,
                    status = ?,
                    source_type = ?,
                    use_for_generation = ?,
                    use_for_diagnosis = ?,
                    use_for_recheck = ?,
                    expect_brand_mention = ?,
                    source_template_id = ?,
                    remark = ?,
                    updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """,
                brandProfileId,
                normalize(request.itemType(), "keyword"),
                request.keywordType(),
                request.questionType(),
                required(request.text(), "关键词或问题不能为空"),
                StringUtils.hasText(request.normalizedText()) ? request.normalizedText().trim().toLowerCase() : request.text().trim().toLowerCase(),
                request.intent(),
                request.clusterName(),
                request.scenario(),
                request.priority() != null ? request.priority() : 3,
                request.searchVolume() != null ? request.searchVolume() : 0L,
                request.competition(),
                request.trend(),
                normalize(request.status(), "active"),
                normalize(request.sourceType(), "manual"),
                request.useForGeneration() != null ? request.useForGeneration() : true,
                request.useForDiagnosis() != null ? request.useForDiagnosis() : true,
                request.useForRecheck() != null ? request.useForRecheck() : true,
                request.expectBrandMention() != null ? request.expectBrandMention() : false,
                sourceTemplateId,
                request.remark(),
                id,
                tenantId
        );

        return getKeywordItem(idText);
    }

    public void deleteKeywordItem(String idText) {
        Long tenantId = requireTenantId();
        Long id = parseRequiredLong(idText, "关键词问题ID格式不正确");
        jdbcTemplate.update("""
                UPDATE keyword_question_item
                SET deleted = 1, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, id, tenantId);
    }

    private KeywordQuestionItemResponse getKeywordItem(String idText) {
        Long tenantId = requireTenantId();
        Long id = parseRequiredLong(idText, "关键词问题ID格式不正确");

        List<KeywordQuestionItemResponse> rows = jdbcTemplate.query("""
                SELECT id, tenant_id, brand_profile_id, item_type, keyword_type, question_type,
                       text, normalized_text, intent, cluster_name, scenario, priority, search_volume,
                       competition, trend, status, source_type,
                       use_for_generation, use_for_diagnosis, use_for_recheck, expect_brand_mention,
                       source_template_id, remark, created_at, updated_at
                FROM keyword_question_item
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, (rs, rowNum) -> mapKeywordItem(rs), id, tenantId);

        if (rows.isEmpty()) {
            throw new BizException("关键词或问题不存在");
        }
        return rows.get(0);
    }

    private KeywordQuestionItemResponse mapKeywordItem(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new KeywordQuestionItemResponse(
                String.valueOf(rs.getLong("id")),
                String.valueOf(rs.getLong("tenant_id")),
                objectId(rs, "brand_profile_id"),
                rs.getString("item_type"),
                rs.getString("keyword_type"),
                rs.getString("question_type"),
                rs.getString("text"),
                rs.getString("normalized_text"),
                rs.getString("intent"),
                rs.getString("cluster_name"),
                rs.getString("scenario"),
                rs.getInt("priority"),
                rs.getLong("search_volume"),
                rs.getBigDecimal("competition"),
                rs.getBigDecimal("trend"),
                rs.getString("status"),
                rs.getString("source_type"),
                rs.getBoolean("use_for_generation"),
                rs.getBoolean("use_for_diagnosis"),
                rs.getBoolean("use_for_recheck"),
                rs.getBoolean("expect_brand_mention"),
                objectId(rs, "source_template_id"),
                rs.getString("remark"),
                String.valueOf(rs.getObject("created_at")),
                String.valueOf(rs.getObject("updated_at"))
        );
    }

    public List<KeywordTemplateIndustryResponse> listKeywordTemplateIndustries() {
        return jdbcTemplate.query("""
                SELECT
                    industry_code,
                    industry_name,
                    sub_industry_code,
                    sub_industry_name,
                    target_audience,
                    COUNT(*) AS template_count
                FROM keyword_question_template
                WHERE status = 'active'
                GROUP BY industry_code, industry_name, sub_industry_code, sub_industry_name, target_audience
                ORDER BY industry_name ASC, sub_industry_name ASC, target_audience ASC
                """, (rs, rowNum) -> new KeywordTemplateIndustryResponse(
                rs.getString("industry_code"),
                rs.getString("industry_name"),
                rs.getString("sub_industry_code"),
                rs.getString("sub_industry_name"),
                rs.getString("target_audience"),
                rs.getLong("template_count")
        ));
    }

    public List<KeywordQuestionTemplateResponse> listKeywordTemplates(
            String industryCode,
            String subIndustryCode,
            String targetAudience,
            String itemType,
            String keywordType,
            String questionType,
            String keyword
    ) {
        StringBuilder sql = new StringBuilder("""
                SELECT
                    id,
                    industry_code,
                    industry_name,
                    sub_industry_code,
                    sub_industry_name,
                    target_audience,
                    item_type,
                    text,
                    keyword_type,
                    question_type,
                    intent,
                    scenario,
                    cluster_name,
                    priority,
                    use_for_generation,
                    use_for_diagnosis,
                    use_for_recheck,
                    expect_brand_mention,
                    status,
                    sort_order,
                    remark
                FROM keyword_question_template
                WHERE status = 'active'
                """);

        List<Object> params = new ArrayList<>();

        if (StringUtils.hasText(industryCode)) {
            sql.append(" AND industry_code = ?");
            params.add(industryCode.trim());
        }
        if (StringUtils.hasText(subIndustryCode)) {
            sql.append(" AND sub_industry_code = ?");
            params.add(subIndustryCode.trim());
        }
        if (StringUtils.hasText(targetAudience)) {
            sql.append(" AND target_audience = ?");
            params.add(targetAudience.trim());
        }
        if (StringUtils.hasText(itemType)) {
            sql.append(" AND item_type = ?");
            params.add(itemType.trim());
        }
        if (StringUtils.hasText(keywordType)) {
            sql.append(" AND keyword_type = ?");
            params.add(keywordType.trim());
        }
        if (StringUtils.hasText(questionType)) {
            sql.append(" AND question_type = ?");
            params.add(questionType.trim());
        }
        if (StringUtils.hasText(keyword)) {
            sql.append(" AND text ILIKE ?");
            params.add("%" + keyword.trim() + "%");
        }

        sql.append(" ORDER BY industry_name ASC, sub_industry_name ASC, priority ASC, sort_order ASC LIMIT 500");

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> mapKeywordTemplate(rs), params.toArray());
    }

    private KeywordQuestionTemplateResponse mapKeywordTemplate(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new KeywordQuestionTemplateResponse(
                String.valueOf(rs.getLong("id")),
                rs.getString("industry_code"),
                rs.getString("industry_name"),
                rs.getString("sub_industry_code"),
                rs.getString("sub_industry_name"),
                rs.getString("target_audience"),
                rs.getString("item_type"),
                rs.getString("text"),
                rs.getString("keyword_type"),
                rs.getString("question_type"),
                rs.getString("intent"),
                rs.getString("scenario"),
                rs.getString("cluster_name"),
                rs.getInt("priority"),
                rs.getBoolean("use_for_generation"),
                rs.getBoolean("use_for_diagnosis"),
                rs.getBoolean("use_for_recheck"),
                rs.getBoolean("expect_brand_mention"),
                rs.getString("status"),
                rs.getInt("sort_order"),
                rs.getString("remark")
        );
    }

    public KeywordOnboardingStateResponse keywordOnboarding(String brandProfileIdText) {
        Long tenantId = requireTenantId();
        Long brandProfileId = parseNullableLong(brandProfileIdText);
        ensureKeywordOnboardingState(tenantId, brandProfileId);
        return getKeywordOnboardingState(tenantId, brandProfileId);
    }

public KeywordOnboardingStateResponse dismissKeywordOnboarding(String brandProfileIdText) {
        Long tenantId = requireTenantId();
        Long brandProfileId = parseNullableLong(brandProfileIdText);
        ensureKeywordOnboardingState(tenantId, brandProfileId);

        if (brandProfileId == null) {
            jdbcTemplate.update("""
                    UPDATE keyword_onboarding_state
                    SET status = 'dismissed',
                        dismissed_at = NOW(),
                        updated_at = NOW()
                    WHERE tenant_id = ?
                      AND brand_profile_id IS NULL
                    """, tenantId);
        } else {
            jdbcTemplate.update("""
                    UPDATE keyword_onboarding_state
                    SET status = 'dismissed',
                        dismissed_at = NOW(),
                        updated_at = NOW()
                    WHERE tenant_id = ?
                      AND brand_profile_id = ?
                    """, tenantId, brandProfileId);
        }

        return getKeywordOnboardingState(tenantId, brandProfileId);
    }



    @Transactional
    public KeywordTemplateImportResponse importKeywordTemplates(KeywordTemplateImportRequest request) {
        Long tenantId = requireTenantId();
        Long userId = UserContext.getUserId();
        Long brandProfileId = parseNullableLong(request.brandProfileId());

        if (request.templateIds() == null || request.templateIds().isEmpty()) {
            throw new BizException("请选择要导入的行业模板");
        }

        List<Long> templateIds = request.templateIds().stream()
                .map(id -> parseRequiredLong(id, "模板ID格式不正确"))
                .distinct()
                .toList();

        String placeholders = String.join(",", Collections.nCopies(templateIds.size(), "?"));
        List<Map<String, Object>> templates = jdbcTemplate.queryForList("""
                SELECT *
                FROM keyword_question_template
                WHERE status = 'active'
                  AND id IN (%s)
                ORDER BY priority ASC, sort_order ASC
                """.formatted(placeholders), templateIds.toArray());

        if (templates.isEmpty()) {
            throw new BizException("未找到可导入的行业模板");
        }

        int imported = 0;
        int skipped = 0;

        for (Map<String, Object> row : templates) {
            String text = String.valueOf(row.get("text")).trim();
            String itemType = String.valueOf(row.get("item_type")).trim();

            Long duplicateCount = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM keyword_question_item
                    WHERE tenant_id = ?
                      AND deleted = 0
                      AND lower(text) = lower(?)
                    """, Long.class, tenantId, text);

            if (duplicateCount != null && duplicateCount > 0) {
                skipped++;
                continue;
            }

            Long id = IdWorker.getId();
            Boolean useForGeneration = request.useForGeneration() != null
                    ? request.useForGeneration()
                    : booleanValue(row.get("use_for_generation"), true);
            Boolean useForDiagnosis = request.useForDiagnosis() != null
                    ? request.useForDiagnosis()
                    : booleanValue(row.get("use_for_diagnosis"), true);
            Boolean useForRecheck = request.useForRecheck() != null
                    ? request.useForRecheck()
                    : booleanValue(row.get("use_for_recheck"), true);
            Boolean expectBrandMention = request.expectBrandMention() != null
                    ? request.expectBrandMention()
                    : booleanValue(row.get("expect_brand_mention"), false);

            jdbcTemplate.update("""
                    INSERT INTO keyword_question_item (
                        id,
                        tenant_id,
                        brand_profile_id,
                        item_type,
                        keyword_type,
                        question_type,
                        text,
                        normalized_text,
                        intent,
                        cluster_name,
                        scenario,
                        priority,
                        search_volume,
                        competition,
                        trend,
                        status,
                        source_type,
                        use_for_generation,
                        use_for_diagnosis,
                        use_for_recheck,
                        expect_brand_mention,
                        source_template_id,
                        imported_from_template_at,
                        remark,
                        deleted,
                        created_by,
                        created_at,
                        updated_at
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, NULL, NULL, 'active', 'template',
                            ?, ?, ?, ?, ?, NOW(), ?, 0, ?, NOW(), NOW())
                    """,
                    id,
                    tenantId,
                    brandProfileId,
                    itemType,
                    stringValue(row.get("keyword_type")),
                    stringValue(row.get("question_type")),
                    text,
                    text.toLowerCase(),
                    stringValue(row.get("intent")),
                    stringValue(row.get("cluster_name")),
                    stringValue(row.get("scenario")),
                    intValue(row.get("priority"), 3),
                    useForGeneration,
                    useForDiagnosis,
                    useForRecheck,
                    expectBrandMention,
                    ((Number) row.get("id")).longValue(),
                    stringValue(row.get("remark")),
                    userId
            );

            imported++;
        }

        completeKeywordOnboarding(
                tenantId,
                brandProfileId,
                normalize(request.industryCode(), templates.get(0).get("industry_code") == null ? null : String.valueOf(templates.get(0).get("industry_code"))),
                normalize(request.subIndustryCode(), templates.get(0).get("sub_industry_code") == null ? null : String.valueOf(templates.get(0).get("sub_industry_code"))),
                normalize(request.targetAudience(), templates.get(0).get("target_audience") == null ? null : String.valueOf(templates.get(0).get("target_audience"))),
                imported,
                userId
        );

        return new KeywordTemplateImportResponse(
                templateIds.size(),
                imported,
                skipped,
                "completed"
        );
    }

private void ensureKeywordOnboardingState(Long tenantId, Long brandProfileId) {
        Long count;
        if (brandProfileId == null) {
            count = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM keyword_onboarding_state
                    WHERE tenant_id = ?
                      AND brand_profile_id IS NULL
                    """, Long.class, tenantId);
        } else {
            count = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM keyword_onboarding_state
                    WHERE tenant_id = ?
                      AND brand_profile_id = ?
                    """, Long.class, tenantId, brandProfileId);
        }

        if (count != null && count > 0) {
            return;
        }

        jdbcTemplate.update("""
                INSERT INTO keyword_onboarding_state (
                    id,
                    tenant_id,
                    brand_profile_id,
                    status,
                    imported_count,
                    created_by,
                    created_at,
                    updated_at
                )
                VALUES (?, ?, ?, 'pending', 0, ?, NOW(), NOW())
                """, IdWorker.getId(), tenantId, brandProfileId, UserContext.getUserId());
    }



private void completeKeywordOnboarding(
            Long tenantId,
            Long brandProfileId,
            String industryCode,
            String subIndustryCode,
            String targetAudience,
            int importedCount,
            Long userId
    ) {
        ensureKeywordOnboardingState(tenantId, brandProfileId);

        if (brandProfileId == null) {
            jdbcTemplate.update("""
                    UPDATE keyword_onboarding_state
                    SET status = 'completed',
                        selected_industry_code = ?,
                        selected_sub_industry_code = ?,
                        selected_audience = ?,
                        imported_count = COALESCE(imported_count, 0) + ?,
                        completed_at = NOW(),
                        updated_at = NOW(),
                        created_by = COALESCE(created_by, ?)
                    WHERE tenant_id = ?
                      AND brand_profile_id IS NULL
                    """,
                    industryCode,
                    subIndustryCode,
                    targetAudience,
                    importedCount,
                    userId,
                    tenantId
            );
        } else {
            jdbcTemplate.update("""
                    UPDATE keyword_onboarding_state
                    SET status = 'completed',
                        selected_industry_code = ?,
                        selected_sub_industry_code = ?,
                        selected_audience = ?,
                        imported_count = COALESCE(imported_count, 0) + ?,
                        completed_at = NOW(),
                        updated_at = NOW(),
                        created_by = COALESCE(created_by, ?)
                    WHERE tenant_id = ?
                      AND brand_profile_id = ?
                    """,
                    industryCode,
                    subIndustryCode,
                    targetAudience,
                    importedCount,
                    userId,
                    tenantId,
                    brandProfileId
            );
        }
    }



private KeywordOnboardingStateResponse getKeywordOnboardingState(Long tenantId, Long brandProfileId) {
        List<KeywordOnboardingStateResponse> rows;

        if (brandProfileId == null) {
            rows = jdbcTemplate.query("""
                    SELECT
                        id,
                        tenant_id,
                        brand_profile_id,
                        status,
                        selected_industry_code,
                        selected_sub_industry_code,
                        selected_audience,
                        imported_count,
                        dismissed_at,
                        completed_at,
                        created_at,
                        updated_at
                    FROM keyword_onboarding_state
                    WHERE tenant_id = ?
                      AND brand_profile_id IS NULL
                    LIMIT 1
                    """, (rs, rowNum) -> mapKeywordOnboardingState(rs, tenantId, brandProfileId), tenantId);
        } else {
            rows = jdbcTemplate.query("""
                    SELECT
                        id,
                        tenant_id,
                        brand_profile_id,
                        status,
                        selected_industry_code,
                        selected_sub_industry_code,
                        selected_audience,
                        imported_count,
                        dismissed_at,
                        completed_at,
                        created_at,
                        updated_at
                    FROM keyword_onboarding_state
                    WHERE tenant_id = ?
                      AND brand_profile_id = ?
                    LIMIT 1
                    """, (rs, rowNum) -> mapKeywordOnboardingState(rs, tenantId, brandProfileId), tenantId, brandProfileId);
        }

        if (rows.isEmpty()) {
            ensureKeywordOnboardingState(tenantId, brandProfileId);
            return getKeywordOnboardingState(tenantId, brandProfileId);
        }

        return rows.get(0);
    }

    private KeywordOnboardingStateResponse mapKeywordOnboardingState(
            java.sql.ResultSet rs,
            Long tenantId,
            Long brandProfileId
    ) throws java.sql.SQLException {
        long activeItemCount = activeKeywordItemCount(tenantId, brandProfileId);
        String status = rs.getString("status");
        boolean shouldShowGuide = "pending".equalsIgnoreCase(status) && activeItemCount == 0;

        return new KeywordOnboardingStateResponse(
                String.valueOf(rs.getLong("id")),
                String.valueOf(rs.getLong("tenant_id")),
                objectId(rs, "brand_profile_id"),
                status,
                rs.getString("selected_industry_code"),
                rs.getString("selected_sub_industry_code"),
                rs.getString("selected_audience"),
                rs.getInt("imported_count"),
                shouldShowGuide,
                activeItemCount,
                rs.getObject("dismissed_at") == null ? null : String.valueOf(rs.getObject("dismissed_at")),
                rs.getObject("completed_at") == null ? null : String.valueOf(rs.getObject("completed_at")),
                String.valueOf(rs.getObject("created_at")),
                String.valueOf(rs.getObject("updated_at"))
        );
    }



    private long activeKeywordItemCount(Long tenantId, Long brandProfileId) {
        if (brandProfileId == null) {
            Long count = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM keyword_question_item
                    WHERE tenant_id = ? AND deleted = 0 AND status = 'active'
                    """, Long.class, tenantId);
            return count == null ? 0L : count;
        }

        Long count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM keyword_question_item
                WHERE tenant_id = ?
                  AND deleted = 0
                  AND status = 'active'
                  AND (brand_profile_id = ? OR brand_profile_id IS NULL)
                """, Long.class, tenantId, brandProfileId);
        return count == null ? 0L : count;
    }

    private String objectId(java.sql.ResultSet rs, String column) throws java.sql.SQLException {
        Object value = rs.getObject(column);
        return value == null ? null : String.valueOf(value);
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private int intValue(Object value, int fallback) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        return fallback;
    }

    private boolean booleanValue(Object value, boolean fallback) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof String text) {
            return Boolean.parseBoolean(text);
        }
        return fallback;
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
