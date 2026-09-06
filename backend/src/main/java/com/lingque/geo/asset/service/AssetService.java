package com.lingque.geo.asset.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.lingque.geo.asset.dto.AssetDtos.*;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.file.dto.FileResponse;
import com.lingque.geo.file.service.FileService;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AssetService {

    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final Set<String> VIDEO_EXTENSIONS = Set.of("mp4", "mov", "webm", "m4v");
    private static final Set<String> ASSET_TYPES = Set.of("image", "document", "video");
    private static final Set<String> ASSET_ROLES = Set.of(
            "source_material", "company", "product", "case", "proof", "article_image", "cover"
    );

    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;
    private final FileService fileService;

    public AssetService(JdbcTemplate jdbcTemplate, TenantGuard tenantGuard, FileService fileService) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
        this.fileService = fileService;
    }

    public PageResponse<AssetResponse> page(
            long pageNo,
            long pageSize,
            String assetType,
            String assetRole,
            String keyword,
            String brandProfileIdText,
            String knowledgeItemIdText
    ) {
        Long tenantId = tenantGuard.requireTenantId();
        long safePageNo = Math.max(1, pageNo);
        long safePageSize = Math.max(1, Math.min(60, pageSize));

        StringBuilder where = new StringBuilder(" WHERE a.tenant_id = ? AND a.deleted = 0 AND f.deleted = 0");
        List<Object> params = new ArrayList<>();
        params.add(tenantId);

        appendFilters(where, params, assetType, assetRole, keyword, brandProfileIdText, knowledgeItemIdText);

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM brand_knowledge_asset a "
                        + "JOIN file_record f ON f.id = a.file_id AND f.tenant_id = a.tenant_id"
                        + where,
                Long.class,
                params.toArray()
        );

        String sql = assetSelectSql() + where
                + " ORDER BY a.sort_order ASC, a.updated_at DESC LIMIT ? OFFSET ?";
        List<Object> pageParams = new ArrayList<>(params);
        pageParams.add(safePageSize);
        pageParams.add((safePageNo - 1) * safePageSize);

        List<AssetResponse> records = jdbcTemplate.query(sql, this::mapAsset, pageParams.toArray());
        return PageResponse.of(safePageNo, safePageSize, total == null ? 0 : total, records);
    }

    public List<AssetResponse> listLegacy(String brandProfileId, String knowledgeItemId, String assetType) {
        return page(1, 200, assetType, null, null, brandProfileId, knowledgeItemId).records();
    }

    public AssetSummaryResponse summary() {
        Long tenantId = tenantGuard.requireTenantId();
        List<Map<String, Object>> typeRows = jdbcTemplate.queryForList("""
                SELECT
                    COUNT(*) AS total,
                    COUNT(*) FILTER (WHERE LOWER(f.file_type) IN ('jpg','jpeg','png','webp','gif')) AS images,
                    COUNT(*) FILTER (WHERE LOWER(f.file_type) IN ('mp4','mov','webm','m4v')) AS videos
                FROM brand_knowledge_asset a
                JOIN file_record f ON f.id = a.file_id AND f.tenant_id = a.tenant_id AND f.deleted = 0
                WHERE a.tenant_id = ? AND a.deleted = 0
                """, tenantId);

        Map<String, Object> totals = typeRows.isEmpty() ? Map.of() : typeRows.get(0);
        long total = number(totals.get("total"));
        long images = number(totals.get("images"));
        long videos = number(totals.get("videos"));

        Map<String, Long> roleCounts = new LinkedHashMap<>();
        for (Map<String, Object> row : jdbcTemplate.queryForList("""
                SELECT asset_role, COUNT(*) AS count
                FROM brand_knowledge_asset
                WHERE tenant_id = ? AND deleted = 0
                GROUP BY asset_role
                """, tenantId)) {
            roleCounts.put(normalize(row.get("asset_role"), "source_material"), number(row.get("count")));
        }

        return new AssetSummaryResponse(total, images, Math.max(0, total - images - videos), videos, roleCounts);
    }

    public AssetResponse get(String idText) {
        Long tenantId = tenantGuard.requireTenantId();
        Long id = parseRequiredLong(idText, "素材ID格式不正确");
        List<AssetResponse> rows = jdbcTemplate.query(
                assetSelectSql() + " WHERE a.id = ? AND a.tenant_id = ? AND a.deleted = 0 AND f.deleted = 0",
                this::mapAsset,
                id,
                tenantId
        );
        if (rows.isEmpty()) {
            throw new BizException("素材不存在");
        }
        return rows.get(0);
    }

    @Transactional
    public AssetResponse upload(
            MultipartFile file,
            String brandProfileId,
            String assetRole,
            String title,
            String description
    ) {
        FileResponse uploaded = fileService.upload(file);
        try {
            return create(new AssetCreateRequest(
                    brandProfileId,
                    null,
                    String.valueOf(uploaded.id()),
                    inferAssetType(uploaded.fileType()),
                    assetRole,
                    StringUtils.hasText(title) ? title : uploaded.originalName(),
                    description,
                    0
            ));
        } catch (RuntimeException error) {
            fileService.delete(String.valueOf(uploaded.id()));
            throw error;
        }
    }

    @Transactional
    public AssetResponse create(AssetCreateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        Long fileId = parseRequiredLong(request.fileId(), "文件ID格式不正确");
        FileResponse file = fileService.getById(String.valueOf(fileId));

        Long duplicate = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM brand_knowledge_asset
                WHERE tenant_id = ? AND file_id = ? AND deleted = 0
                """, Long.class, tenantId, fileId);
        if (duplicate != null && duplicate > 0) {
            throw new BizException("该文件已经登记为素材");
        }

        Long brandProfileId = parseNullableLong(request.brandProfileId());
        if (brandProfileId != null) validateBrandProfile(tenantId, brandProfileId);

        Long knowledgeItemId = parseNullableLong(request.knowledgeItemId());
        if (knowledgeItemId != null) validateKnowledgeItem(tenantId, knowledgeItemId);

        String type = normalizeAssetType(request.assetType(), file.fileType());
        String role = normalizeAssetRole(request.assetRole());
        String title = optional(request.title(), 255, "素材名称");
        if (!StringUtils.hasText(title)) title = file.originalName();

        Long id = IdWorker.getId();
        jdbcTemplate.update("""
                INSERT INTO brand_knowledge_asset (
                    id, tenant_id, brand_profile_id, knowledge_item_id, file_id,
                    asset_type, asset_role, title, description, sort_order,
                    deleted, created_by, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, NOW(), NOW())
                """,
                id,
                tenantId,
                brandProfileId,
                knowledgeItemId,
                fileId,
                type,
                role,
                title,
                optional(request.description(), 2000, "素材说明"),
                request.sortOrder() == null ? 0 : request.sortOrder(),
                userId
        );

        if (knowledgeItemId != null) {
            createRelation(new AssetRelationRequest(
                    String.valueOf(id), String.valueOf(knowledgeItemId), "evidence", 3, null, null, null
            ));
        }
        return get(String.valueOf(id));
    }

    public AssetResponse update(String idText, AssetUpdateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long id = parseRequiredLong(idText, "素材ID格式不正确");
        AssetResponse current = get(idText);

        String type = StringUtils.hasText(request.assetType())
                ? normalizeAssetType(request.assetType(), current.fileType())
                : current.assetType();
        String role = StringUtils.hasText(request.assetRole())
                ? normalizeAssetRole(request.assetRole())
                : current.assetRole();
        String title = request.title() == null
                ? current.title()
                : required(request.title(), 255, "素材名称不能为空");
        String description = request.description() == null
                ? current.description()
                : optional(request.description(), 2000, "素材说明");
        int sortOrder = request.sortOrder() == null ? current.sortOrder() : request.sortOrder();

        int updated = jdbcTemplate.update("""
                UPDATE brand_knowledge_asset
                SET asset_type = ?, asset_role = ?, title = ?, description = ?, sort_order = ?, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, type, role, title, description, sortOrder, id, tenantId);
        if (updated == 0) throw new BizException("素材不存在");
        return get(idText);
    }

    @Transactional
    public void delete(String idText) {
        Long tenantId = tenantGuard.requireTenantId();
        Long id = parseRequiredLong(idText, "素材ID格式不正确");
        int updated = jdbcTemplate.update("""
                UPDATE brand_knowledge_asset
                SET deleted = 1, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, id, tenantId);
        if (updated == 0) throw new BizException("素材不存在");

        jdbcTemplate.update("""
                UPDATE brand_knowledge_asset_relation
                SET deleted = TRUE, updated_at = NOW()
                WHERE asset_id = ? AND tenant_id = ? AND deleted = FALSE
                """, id, tenantId);
    }

    @Transactional
    public BatchDeleteResponse batchDelete(BatchDeleteRequest request) {
        if (request == null || request.ids() == null || request.ids().isEmpty()) {
            throw new BizException("请选择要删除的素材");
        }
        if (request.ids().size() > 100) {
            throw new BizException("单次最多删除100个素材");
        }

        int deleted = 0;
        for (String id : request.ids().stream().distinct().toList()) {
            delete(id);
            deleted++;
        }
        return new BatchDeleteResponse(deleted);
    }

    public List<AssetRelationResponse> listAssetRelations(String assetIdText) {
        Long tenantId = tenantGuard.requireTenantId();
        Long assetId = parseRequiredLong(assetIdText, "素材ID格式不正确");
        requireAssetBrandProfile(tenantId, assetId);
        return queryRelations(" AND r.asset_id = ?", tenantId, assetId);
    }

    public List<AssetRelationResponse> listKnowledgeItemRelations(String knowledgeItemIdText) {
        Long tenantId = tenantGuard.requireTenantId();
        Long knowledgeItemId = parseRequiredLong(knowledgeItemIdText, "知识项ID格式不正确");
        requireKnowledgeItemBrandProfile(tenantId, knowledgeItemId);
        return queryRelations(" AND r.knowledge_item_id = ?", tenantId, knowledgeItemId);
    }

    @Transactional
    public AssetRelationResponse createRelation(AssetRelationRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        Long assetId = parseRequiredLong(request.assetId(), "素材ID格式不正确");
        Long knowledgeItemId = parseRequiredLong(request.knowledgeItemId(), "知识项ID格式不正确");

        Long assetBrandProfileId = requireAssetBrandProfile(tenantId, assetId);
        Long itemBrandProfileId = requireKnowledgeItemBrandProfile(tenantId, knowledgeItemId);
        if (assetBrandProfileId != null && itemBrandProfileId != null && !assetBrandProfileId.equals(itemBrandProfileId)) {
            throw new BizException("素材和知识条目不属于同一企业档案");
        }
        Long brandProfileId = assetBrandProfileId != null ? assetBrandProfileId : itemBrandProfileId;

        Long exists = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM brand_knowledge_asset_relation
                WHERE tenant_id = ? AND asset_id = ? AND knowledge_item_id = ? AND deleted = FALSE
                """, Long.class, tenantId, assetId, knowledgeItemId);
        if (exists != null && exists > 0) throw new BizException("该素材已关联此知识条目");

        Long id = IdWorker.getId();
        jdbcTemplate.update("""
                INSERT INTO brand_knowledge_asset_relation (
                    id, tenant_id, brand_profile_id, asset_id, knowledge_item_id,
                    relation_type, evidence_strength, quote_text, page_no, remark,
                    deleted, created_by, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, FALSE, ?, NOW(), NOW())
                """,
                id,
                tenantId,
                brandProfileId,
                assetId,
                knowledgeItemId,
                normalize(request.relationType(), "evidence"),
                normalizeEvidenceStrength(request.evidenceStrength()),
                optional(request.quoteText(), 2000, "引用内容"),
                request.pageNo(),
                optional(request.remark(), 1000, "关联备注"),
                userId
        );
        return getRelation(String.valueOf(id));
    }

    public void deleteRelation(String relationIdText) {
        Long tenantId = tenantGuard.requireTenantId();
        Long relationId = parseRequiredLong(relationIdText, "关联关系ID格式不正确");
        int updated = jdbcTemplate.update("""
                UPDATE brand_knowledge_asset_relation
                SET deleted = TRUE, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = FALSE
                """, relationId, tenantId);
        if (updated == 0) throw new BizException("关联关系不存在");
    }

    public void deleteRelation(String assetIdText, String relationIdText) {
        Long tenantId = tenantGuard.requireTenantId();
        Long assetId = parseRequiredLong(assetIdText, "素材ID格式不正确");
        Long relationId = parseRequiredLong(relationIdText, "关联关系ID格式不正确");
        int updated = jdbcTemplate.update("""
                UPDATE brand_knowledge_asset_relation
                SET deleted = TRUE, updated_at = NOW()
                WHERE id = ? AND asset_id = ? AND tenant_id = ? AND deleted = FALSE
                """, relationId, assetId, tenantId);
        if (updated == 0) throw new BizException("关联关系不存在");
    }

    private void appendFilters(
            StringBuilder where,
            List<Object> params,
            String assetType,
            String assetRole,
            String keyword,
            String brandProfileIdText,
            String knowledgeItemIdText
    ) {
        if (StringUtils.hasText(assetType) && !"all".equalsIgnoreCase(assetType)) {
            String normalizedType = assetType.trim().toLowerCase(Locale.ROOT);
            if ("image".equals(normalizedType)) {
                where.append(" AND LOWER(f.file_type) IN ('jpg','jpeg','png','webp','gif')");
            } else if ("video".equals(normalizedType)) {
                where.append(" AND LOWER(f.file_type) IN ('mp4','mov','webm','m4v')");
            } else if ("document".equals(normalizedType)) {
                where.append(" AND LOWER(f.file_type) NOT IN ('jpg','jpeg','png','webp','gif','mp4','mov','webm','m4v')");
            } else {
                throw new BizException("素材类型不正确");
            }
        }
        if (StringUtils.hasText(assetRole) && !"all".equalsIgnoreCase(assetRole)) {
            String normalizedRole = normalizeAssetRole(assetRole);
            if ("source_material".equals(normalizedRole)) {
                where.append(" AND a.asset_role IN ('source_material', 'company')");
            } else {
                where.append(" AND a.asset_role = ?");
                params.add(normalizedRole);
            }
        }
        if (StringUtils.hasText(keyword)) {
            String q = "%" + keyword.trim() + "%";
            where.append(" AND (a.title ILIKE ? OR a.description ILIKE ? OR f.original_name ILIKE ?)");
            params.add(q);
            params.add(q);
            params.add(q);
        }
        Long brandProfileId = parseNullableLong(brandProfileIdText);
        if (brandProfileId != null) {
            where.append(" AND a.brand_profile_id = ?");
            params.add(brandProfileId);
        }
        Long knowledgeItemId = parseNullableLong(knowledgeItemIdText);
        if (knowledgeItemId != null) {
            where.append(" AND (a.knowledge_item_id = ? OR EXISTS (SELECT 1 FROM brand_knowledge_asset_relation rr WHERE rr.tenant_id = a.tenant_id AND rr.asset_id = a.id AND rr.knowledge_item_id = ? AND rr.deleted = FALSE))");
            params.add(knowledgeItemId);
            params.add(knowledgeItemId);
        }
    }

    private String assetSelectSql() {
        return """
                SELECT
                    a.id, a.tenant_id, a.brand_profile_id, a.knowledge_item_id, a.file_id,
                    a.asset_type, a.asset_role, a.title, a.description, a.sort_order,
                    f.file_name, f.original_name, f.file_url, f.file_size, f.file_type,
                    f.mime_type, f.storage_type, f.thumbnail_url, f.thumbnail_status,
                    f.thumbnail_width, f.thumbnail_height, f.thumbnail_size,
                    (SELECT COUNT(*) FROM brand_knowledge_asset_relation r
                     WHERE r.tenant_id = a.tenant_id AND r.asset_id = a.id AND r.deleted = FALSE) AS knowledge_count,
                    a.created_at, a.updated_at
                FROM brand_knowledge_asset a
                JOIN file_record f ON f.id = a.file_id AND f.tenant_id = a.tenant_id
                """;
    }

    private AssetResponse mapAsset(ResultSet rs, int rowNum) throws SQLException {
        return new AssetResponse(
                stringId(rs, "id"),
                stringId(rs, "tenant_id"),
                nullableId(rs, "brand_profile_id"),
                nullableId(rs, "knowledge_item_id"),
                stringId(rs, "file_id"),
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
                nullableInt(rs, "thumbnail_width"),
                nullableInt(rs, "thumbnail_height"),
                nullableLong(rs, "thumbnail_size"),
                rs.getLong("knowledge_count"),
                String.valueOf(rs.getObject("created_at")),
                String.valueOf(rs.getObject("updated_at"))
        );
    }

    private AssetRelationResponse getRelation(String idText) {
        Long tenantId = tenantGuard.requireTenantId();
        Long id = parseRequiredLong(idText, "关联关系ID格式不正确");
        List<AssetRelationResponse> rows = jdbcTemplate.query(
                relationSelectSql() + " AND r.id = ? LIMIT 1",
                this::mapRelation,
                tenantId,
                id
        );
        if (rows.isEmpty()) throw new BizException("关联关系不存在");
        return rows.get(0);
    }

    private List<AssetRelationResponse> queryRelations(String condition, Long tenantId, Long id) {
        return jdbcTemplate.query(
                relationSelectSql() + condition + " ORDER BY r.updated_at DESC LIMIT 200",
                this::mapRelation,
                tenantId,
                id
        );
    }

    private String relationSelectSql() {
        return """
                SELECT r.id, r.tenant_id, r.brand_profile_id, r.asset_id, r.knowledge_item_id,
                       r.relation_type, r.evidence_strength, r.quote_text, r.page_no, r.remark,
                       a.title AS asset_title, a.asset_type, f.file_name, f.original_name,
                       f.file_url, f.file_size, f.file_type,
                       i.title AS knowledge_title, i.category AS knowledge_category,
                       r.created_at, r.updated_at
                FROM brand_knowledge_asset_relation r
                JOIN brand_knowledge_asset a ON a.id = r.asset_id AND a.tenant_id = r.tenant_id AND a.deleted = 0
                JOIN file_record f ON f.id = a.file_id AND f.tenant_id = r.tenant_id AND f.deleted = 0
                JOIN brand_knowledge_item i ON i.id = r.knowledge_item_id AND i.tenant_id = r.tenant_id AND i.deleted = 0
                WHERE r.tenant_id = ? AND r.deleted = FALSE
                """;
    }

    private AssetRelationResponse mapRelation(ResultSet rs, int rowNum) throws SQLException {
        return new AssetRelationResponse(
                stringId(rs, "id"), stringId(rs, "tenant_id"), nullableId(rs, "brand_profile_id"),
                stringId(rs, "asset_id"), stringId(rs, "knowledge_item_id"),
                rs.getString("relation_type"), rs.getInt("evidence_strength"), rs.getString("quote_text"),
                nullableInt(rs, "page_no"), rs.getString("remark"), rs.getString("asset_title"),
                rs.getString("asset_type"), rs.getString("file_name"), rs.getString("original_name"),
                rs.getString("file_url"), rs.getLong("file_size"), rs.getString("file_type"),
                rs.getString("knowledge_title"), rs.getString("knowledge_category"),
                String.valueOf(rs.getObject("created_at")), String.valueOf(rs.getObject("updated_at"))
        );
    }

    private Long requireAssetBrandProfile(Long tenantId, Long assetId) {
        List<Long> rows = jdbcTemplate.query("""
                SELECT brand_profile_id FROM brand_knowledge_asset
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, (rs, rowNum) -> nullableLong(rs, "brand_profile_id"), assetId, tenantId);
        if (rows.isEmpty()) throw new BizException("素材不存在");
        return rows.get(0);
    }

    private Long requireKnowledgeItemBrandProfile(Long tenantId, Long knowledgeItemId) {
        List<Long> rows = jdbcTemplate.query("""
                SELECT brand_profile_id FROM brand_knowledge_item
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, (rs, rowNum) -> nullableLong(rs, "brand_profile_id"), knowledgeItemId, tenantId);
        if (rows.isEmpty()) throw new BizException("知识条目不存在");
        return rows.get(0);
    }

    private void validateBrandProfile(Long tenantId, Long brandProfileId) {
        Long count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM brand_profile WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, Long.class, brandProfileId, tenantId);
        if (count == null || count == 0) throw new BizException("企业档案不存在");
    }

    private void validateKnowledgeItem(Long tenantId, Long knowledgeItemId) {
        requireKnowledgeItemBrandProfile(tenantId, knowledgeItemId);
    }

    private String normalizeAssetType(String requested, String fileType) {
        String type = StringUtils.hasText(requested)
                ? requested.trim().toLowerCase(Locale.ROOT)
                : inferAssetType(fileType);
        if (!ASSET_TYPES.contains(type)) throw new BizException("素材类型不正确");
        return type;
    }

    private String inferAssetType(String fileType) {
        String extension = normalize(fileType, "").toLowerCase(Locale.ROOT);
        if (IMAGE_EXTENSIONS.contains(extension)) return "image";
        if (VIDEO_EXTENSIONS.contains(extension)) return "video";
        return "document";
    }

    private String normalizeAssetRole(String value) {
        String role = normalize(value, "source_material").toLowerCase(Locale.ROOT);
        if (!ASSET_ROLES.contains(role)) throw new BizException("素材用途不正确");
        return role;
    }

    private int normalizeEvidenceStrength(Integer value) {
        return value == null ? 3 : Math.max(1, Math.min(5, value));
    }

    private String required(String value, int maxLength, String message) {
        if (!StringUtils.hasText(value)) throw new BizException(message);
        return optional(value, maxLength, message);
    }

    private String optional(String value, int maxLength, String label) {
        if (!StringUtils.hasText(value)) return null;
        String normalized = value.trim();
        if (normalized.length() > maxLength) throw new BizException(label + "不能超过" + maxLength + "个字符");
        return normalized;
    }

    private String normalize(Object value, String fallback) {
        return value == null || !StringUtils.hasText(String.valueOf(value)) ? fallback : String.valueOf(value).trim();
    }

    private long number(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private Long parseNullableLong(String value) {
        return StringUtils.hasText(value) ? parseRequiredLong(value, "ID格式不正确") : null;
    }

    private Long parseRequiredLong(String value, String message) {
        try {
            return Long.valueOf(value);
        } catch (Exception error) {
            throw new BizException(message);
        }
    }

    private String stringId(ResultSet rs, String column) throws SQLException {
        return String.valueOf(rs.getLong(column));
    }

    private String nullableId(ResultSet rs, String column) throws SQLException {
        Long value = nullableLong(rs, column);
        return value == null ? null : String.valueOf(value);
    }

    private Long nullableLong(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);
        return value == null ? null : ((Number) value).longValue();
    }

    private Integer nullableInt(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);
        return value == null ? null : ((Number) value).intValue();
    }
}
