package com.lingque.geo.conversion.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.conversion.dto.ConversionTargetDtos.ConversionTargetRequest;
import com.lingque.geo.conversion.dto.ConversionTargetDtos.ConversionTargetResponse;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ConversionTargetService {

    private static final List<String> TARGET_TYPES = List.of("brand", "action");
    private static final List<String> STATUSES = List.of("active", "inactive");
    private static final List<String> ACTION_TYPES = List.of(
            "consultation", "lead_form", "phone", "wechat", "website", "download", "purchase", "other"
    );

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public ConversionTargetService(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public List<ConversionTargetResponse> list(String targetType, String keyword, String status) {
        Long tenantId = requireTenantId();
        StringBuilder sql = new StringBuilder("""
                SELECT id, target_type, name, target_value, aliases_json, action_type,
                       description, status, priority, created_at, updated_at
                FROM conversion_target
                WHERE tenant_id = ? AND deleted = 0
                """);
        List<Object> params = new ArrayList<>();
        params.add(tenantId);

        if (StringUtils.hasText(targetType)) {
            sql.append(" AND target_type = ?");
            params.add(normalizeTargetType(targetType));
        }
        if (StringUtils.hasText(keyword)) {
            sql.append(" AND (name ILIKE ? OR target_value ILIKE ? OR aliases_json ILIKE ?)");
            String pattern = "%" + keyword.trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (StringUtils.hasText(status)) {
            sql.append(" AND status = ?");
            params.add(normalizeStatus(status));
        }
        sql.append(" ORDER BY priority ASC, updated_at DESC, id DESC");

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> map(rs), params.toArray());
    }

    public ConversionTargetResponse get(String idText) {
        Long tenantId = requireTenantId();
        Long id = parseId(idText);
        List<ConversionTargetResponse> rows = jdbcTemplate.query("""
                SELECT id, target_type, name, target_value, aliases_json, action_type,
                       description, status, priority, created_at, updated_at
                FROM conversion_target
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, (rs, rowNum) -> map(rs), id, tenantId);
        if (rows.isEmpty()) {
            throw new BizException("转化目标不存在");
        }
        return rows.get(0);
    }

    @Transactional
    public ConversionTargetResponse create(ConversionTargetRequest request) {
        Long tenantId = requireTenantId();
        NormalizedTarget target = normalize(request);
        ensureUniqueName(tenantId, null, target.targetType(), target.name());
        Long id = IdWorker.getId();

        jdbcTemplate.update("""
                INSERT INTO conversion_target (
                    id, tenant_id, target_type, name, target_value, aliases_json,
                    action_type, description, status, priority, created_by,
                    deleted, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, NOW(), NOW())
                """,
                id,
                tenantId,
                target.targetType(),
                target.name(),
                target.targetValue(),
                toJson(target.aliases()),
                target.actionType(),
                target.description(),
                target.status(),
                target.priority(),
                UserContext.getUserId()
        );
        return get(String.valueOf(id));
    }

    @Transactional
    public ConversionTargetResponse update(String idText, ConversionTargetRequest request) {
        Long tenantId = requireTenantId();
        Long id = parseId(idText);
        get(idText);
        NormalizedTarget target = normalize(request);
        ensureUniqueName(tenantId, id, target.targetType(), target.name());

        jdbcTemplate.update("""
                UPDATE conversion_target
                SET target_type = ?, name = ?, target_value = ?, aliases_json = ?,
                    action_type = ?, description = ?, status = ?, priority = ?, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """,
                target.targetType(),
                target.name(),
                target.targetValue(),
                toJson(target.aliases()),
                target.actionType(),
                target.description(),
                target.status(),
                target.priority(),
                id,
                tenantId
        );
        return get(idText);
    }

    public void delete(String idText) {
        Long tenantId = requireTenantId();
        Long id = parseId(idText);
        int updated = jdbcTemplate.update("""
                UPDATE conversion_target
                SET deleted = 1, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, id, tenantId);
        if (updated == 0) {
            throw new BizException("转化目标不存在");
        }
    }

    private ConversionTargetResponse map(ResultSet rs) throws SQLException {
        return new ConversionTargetResponse(
                String.valueOf(rs.getLong("id")),
                rs.getString("target_type"),
                rs.getString("name"),
                rs.getString("target_value"),
                parseAliases(rs.getString("aliases_json")),
                rs.getString("action_type"),
                rs.getString("description"),
                rs.getString("status"),
                rs.getInt("priority"),
                String.valueOf(rs.getObject("created_at")),
                String.valueOf(rs.getObject("updated_at"))
        );
    }

    private NormalizedTarget normalize(ConversionTargetRequest request) {
        if (request == null) {
            throw new BizException("请填写转化目标");
        }
        String targetType = normalizeTargetType(request.targetType());
        String name = required(request.name(), "目标名称不能为空", 120);
        String targetValue = required(
                request.targetValue(),
                targetType.equals("brand") ? "品牌规范名称不能为空" : "行动承接信息不能为空",
                500
        );
        String actionType = targetType.equals("action") ? normalizeActionType(request.actionType()) : null;
        return new NormalizedTarget(
                targetType,
                name,
                targetValue,
                normalizeAliases(request.aliases()),
                actionType,
                optional(request.description(), 500),
                normalizeStatus(request.status()),
                normalizePriority(request.priority())
        );
    }

    private List<String> normalizeAliases(List<String> input) {
        LinkedHashSet<String> values = new LinkedHashSet<>();
        if (input == null) {
            return List.of();
        }
        for (String value : input) {
            if (!StringUtils.hasText(value)) {
                continue;
            }
            String normalized = value.trim();
            if (normalized.length() > 80) {
                throw new BizException("别名或触发表达不能超过80个字符");
            }
            if (values.size() >= 30) {
                throw new BizException("别名或触发表达最多填写30项");
            }
            values.add(normalized);
        }
        return new ArrayList<>(values);
    }

    private List<String> parseAliases(String value) {
        if (!StringUtils.hasText(value)) {
            return List.of();
        }
        try {
            List<String> aliases = objectMapper.readValue(value, new TypeReference<List<String>>() { });
            return normalizeAliases(aliases);
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new BizException("转化目标保存失败");
        }
    }

    private void ensureUniqueName(Long tenantId, Long excludeId, String targetType, String name) {
        String sql = "SELECT COUNT(*) FROM conversion_target "
                + "WHERE tenant_id = ? AND target_type = ? AND deleted = 0 AND lower(name) = lower(?)";
        List<Object> params = new ArrayList<>(List.of(tenantId, targetType, name));
        if (excludeId != null) {
            sql += " AND id != ?";
            params.add(excludeId);
        }
        Long count = jdbcTemplate.queryForObject(sql, Long.class, params.toArray());
        if (count != null && count > 0) {
            throw new BizException("同类目标名称已存在");
        }
    }

    private Long requireTenantId() {
        Long tenantId = UserContext.getTenantId();
        if (tenantId == null) {
            throw new BizException("未获取到租户信息");
        }
        return tenantId;
    }

    private Long parseId(String value) {
        try {
            return Long.valueOf(value);
        } catch (Exception e) {
            throw new BizException("转化目标ID格式不正确");
        }
    }

    private String normalizeTargetType(String value) {
        String normalized = StringUtils.hasText(value) ? value.trim().toLowerCase(Locale.ROOT) : "brand";
        if (!TARGET_TYPES.contains(normalized)) {
            throw new BizException("转化目标类型不正确");
        }
        return normalized;
    }

    private String normalizeStatus(String value) {
        String normalized = StringUtils.hasText(value) ? value.trim().toLowerCase(Locale.ROOT) : "active";
        if (!STATUSES.contains(normalized)) {
            throw new BizException("转化目标状态不正确");
        }
        return normalized;
    }

    private String normalizeActionType(String value) {
        String normalized = StringUtils.hasText(value) ? value.trim().toLowerCase(Locale.ROOT) : "consultation";
        if (!ACTION_TYPES.contains(normalized)) {
            throw new BizException("行动类型不正确");
        }
        return normalized;
    }

    private int normalizePriority(Integer value) {
        int priority = value == null ? 3 : value;
        if (priority < 1 || priority > 5) {
            throw new BizException("优先级必须在1到5之间");
        }
        return priority;
    }

    private String required(String value, String message, int maxLength) {
        if (!StringUtils.hasText(value)) {
            throw new BizException(message);
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BizException("字段不能超过" + maxLength + "个字符");
        }
        return normalized;
    }

    private String optional(String value, int maxLength) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BizException("字段不能超过" + maxLength + "个字符");
        }
        return normalized;
    }

    private record NormalizedTarget(
            String targetType,
            String name,
            String targetValue,
            List<String> aliases,
            String actionType,
            String description,
            String status,
            int priority
    ) {
    }
}
