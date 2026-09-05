package com.lingque.geo.keyword.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.keyword.dto.KeywordGroupDtos.KeywordGroupDetailResponse;
import com.lingque.geo.keyword.dto.KeywordGroupDtos.KeywordGroupPreviewRequest;
import com.lingque.geo.keyword.dto.KeywordGroupDtos.KeywordGroupPreviewResponse;
import com.lingque.geo.keyword.dto.KeywordGroupDtos.KeywordGroupRequest;
import com.lingque.geo.keyword.dto.KeywordGroupDtos.KeywordGroupSummaryResponse;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class KeywordGroupService {

    public static final List<String> TERM_TYPES = List.of("region", "modifier", "core", "industry", "question");
    public static final List<String> DEFAULT_RULES = List.of("1234", "134", "234", "12345", "1345");

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public KeywordGroupService(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public List<KeywordGroupSummaryResponse> list(String keyword, String status) {
        Long tenantId = requireTenantId();
        StringBuilder sql = new StringBuilder("""
                SELECT id, name, business_type, core_business, status,
                       terms_json, combination_rules_json, created_at, updated_at
                FROM keyword_group
                WHERE tenant_id = ? AND deleted = 0
                """);
        List<Object> params = new ArrayList<>();
        params.add(tenantId);

        if (StringUtils.hasText(keyword)) {
            sql.append(" AND (name ILIKE ? OR core_business ILIKE ? OR terms_json ILIKE ?)");
            String pattern = "%" + keyword.trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (StringUtils.hasText(status)) {
            sql.append(" AND status = ?");
            params.add(normalizeStatus(status));
        }
        sql.append(" ORDER BY updated_at DESC, id DESC");

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            Map<String, List<String>> terms = parseTerms(rs.getString("terms_json"));
            List<String> rules = parseRules(rs.getString("combination_rules_json"));
            Preview preview = buildPreview(terms, rules, 0);
            return new KeywordGroupSummaryResponse(
                    String.valueOf(rs.getLong("id")),
                    rs.getString("name"),
                    rs.getString("business_type"),
                    rs.getString("core_business"),
                    rs.getString("status"),
                    terms.values().stream().mapToInt(List::size).sum(),
                    preview.keywordCount(),
                    preview.questionCount(),
                    String.valueOf(rs.getObject("created_at")),
                    String.valueOf(rs.getObject("updated_at"))
            );
        }, params.toArray());
    }

    public KeywordGroupDetailResponse get(String idText) {
        Long tenantId = requireTenantId();
        Long id = parseId(idText);
        List<KeywordGroupDetailResponse> rows = jdbcTemplate.query("""
                SELECT id, name, business_type, core_business, description, status,
                       terms_json, combination_rules_json, created_at, updated_at
                FROM keyword_group
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, (rs, rowNum) -> mapDetail(rs), id, tenantId);
        if (rows.isEmpty()) {
            throw new BizException("关键词组不存在");
        }
        return rows.get(0);
    }

    @Transactional
    public KeywordGroupDetailResponse create(KeywordGroupRequest request) {
        Long tenantId = requireTenantId();
        requireRequest(request);
        String name = required(request.name(), "词组名称不能为空", 120);
        ensureUniqueName(tenantId, null, name);
        Map<String, List<String>> terms = normalizeTerms(request.terms());
        List<String> rules = normalizeRules(request.combinationRules());
        requireCoreTerms(terms);

        Long id = IdWorker.getId();
        jdbcTemplate.update("""
                INSERT INTO keyword_group (
                    id, tenant_id, name, business_type, core_business, description,
                    status, terms_json, combination_rules_json, created_by,
                    deleted, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, NOW(), NOW())
                """,
                id,
                tenantId,
                name,
                optional(request.businessType(), 80),
                optional(request.coreBusiness(), 160),
                optional(request.description(), 500),
                normalizeStatus(request.status()),
                toJson(terms),
                toJson(rules),
                UserContext.getUserId()
        );
        return get(String.valueOf(id));
    }

    @Transactional
    public KeywordGroupDetailResponse update(String idText, KeywordGroupRequest request) {
        Long tenantId = requireTenantId();
        requireRequest(request);
        Long id = parseId(idText);
        get(idText);

        String name = required(request.name(), "词组名称不能为空", 120);
        ensureUniqueName(tenantId, id, name);
        Map<String, List<String>> terms = normalizeTerms(request.terms());
        List<String> rules = normalizeRules(request.combinationRules());
        requireCoreTerms(terms);

        jdbcTemplate.update("""
                UPDATE keyword_group
                SET name = ?, business_type = ?, core_business = ?, description = ?,
                    status = ?, terms_json = ?, combination_rules_json = ?, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """,
                name,
                optional(request.businessType(), 80),
                optional(request.coreBusiness(), 160),
                optional(request.description(), 500),
                normalizeStatus(request.status()),
                toJson(terms),
                toJson(rules),
                id,
                tenantId
        );
        return get(idText);
    }

    public void delete(String idText) {
        Long tenantId = requireTenantId();
        Long id = parseId(idText);
        int updated = jdbcTemplate.update("""
                UPDATE keyword_group
                SET deleted = 1, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, id, tenantId);
        if (updated == 0) {
            throw new BizException("关键词组不存在");
        }
    }

    public KeywordGroupPreviewResponse preview(KeywordGroupPreviewRequest request) {
        requireTenantId();
        requireRequest(request);
        Map<String, List<String>> terms = normalizeTerms(request.terms());
        List<String> rules = normalizeRules(request.combinationRules());
        requireCoreTerms(terms);
        int limit = request.limit() == null ? 80 : Math.max(10, Math.min(200, request.limit()));
        Preview preview = buildPreview(terms, rules, limit);
        return new KeywordGroupPreviewResponse(
                preview.keywords(),
                preview.questions(),
                preview.keywordCount(),
                preview.questionCount(),
                preview.keywordCount() + preview.questionCount() > limit
        );
    }

    private KeywordGroupDetailResponse mapDetail(ResultSet rs) throws SQLException {
        Map<String, List<String>> terms = parseTerms(rs.getString("terms_json"));
        List<String> rules = parseRules(rs.getString("combination_rules_json"));
        Preview preview = buildPreview(terms, rules, 30);
        return new KeywordGroupDetailResponse(
                String.valueOf(rs.getLong("id")),
                rs.getString("name"),
                rs.getString("business_type"),
                rs.getString("core_business"),
                rs.getString("description"),
                rs.getString("status"),
                terms,
                rules,
                preview.keywords(),
                preview.questions(),
                preview.keywordCount(),
                preview.questionCount(),
                String.valueOf(rs.getObject("created_at")),
                String.valueOf(rs.getObject("updated_at"))
        );
    }

    private Preview buildPreview(Map<String, List<String>> terms, List<String> rules, int limit) {
        Set<String> keywords = new LinkedHashSet<>();
        Set<String> questions = new LinkedHashSet<>();
        long keywordCount = 0;
        long questionCount = 0;

        for (String rule : rules) {
            List<List<String>> groups = new ArrayList<>();
            boolean valid = true;
            for (char digit : rule.toCharArray()) {
                List<String> values = terms.get(TERM_TYPES.get(digit - '1'));
                if (values == null || values.isEmpty()) {
                    valid = false;
                    break;
                }
                groups.add(values);
            }
            if (!valid) {
                continue;
            }

            long count = 1;
            for (List<String> group : groups) {
                count = Math.min(1_000_000L, count * group.size());
            }
            boolean isQuestion = rule.indexOf('5') >= 0;
            if (isQuestion) {
                questionCount += count;
            } else {
                keywordCount += count;
            }

            if (limit > 0 && keywords.size() + questions.size() < limit) {
                collectCombinations(groups, 0, new StringBuilder(), isQuestion ? questions : keywords, limit);
            }
        }

        return new Preview(
                new ArrayList<>(keywords),
                new ArrayList<>(questions),
                keywordCount,
                questionCount
        );
    }

    private void collectCombinations(
            List<List<String>> groups,
            int index,
            StringBuilder current,
            Set<String> output,
            int limit
    ) {
        if (output.size() >= limit) {
            return;
        }
        if (index == groups.size()) {
            String value = current.toString().replaceAll("\\s+", " ").trim();
            if (StringUtils.hasText(value)) {
                output.add(value);
            }
            return;
        }
        int length = current.length();
        for (String term : groups.get(index)) {
            current.append(term);
            collectCombinations(groups, index + 1, current, output, limit);
            current.setLength(length);
            if (output.size() >= limit) {
                break;
            }
        }
    }

    private Map<String, List<String>> normalizeTerms(Map<String, List<String>> input) {
        Map<String, List<String>> result = new LinkedHashMap<>();
        for (String type : TERM_TYPES) {
            LinkedHashSet<String> values = new LinkedHashSet<>();
            if (input != null && input.get(type) != null) {
                for (String value : input.get(type)) {
                    if (!StringUtils.hasText(value)) {
                        continue;
                    }
                    String normalized = value.trim();
                    if (normalized.length() > 80) {
                        throw new BizException("组合词不能超过80个字符");
                    }
                    if (values.size() >= 100) {
                        throw new BizException("每类组合词最多填写100项");
                    }
                    values.add(normalized);
                }
            }
            result.put(type, new ArrayList<>(values));
        }
        return result;
    }

    private List<String> normalizeRules(List<String> input) {
        List<String> source = input == null || input.isEmpty() ? DEFAULT_RULES : input;
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String raw : source) {
            if (!StringUtils.hasText(raw)) {
                continue;
            }
            String rule = raw.trim();
            if (!rule.matches("[1-5]{1,5}") || rule.indexOf('3') < 0) {
                throw new BizException("组合规则只能由1-5组成，且必须包含核心词");
            }
            long distinctDigits = rule.chars().distinct().count();
            if (distinctDigits != rule.length()) {
                throw new BizException("同一组合规则不能重复使用词类");
            }
            result.add(rule);
        }
        if (result.isEmpty()) {
            throw new BizException("请至少配置一条组合规则");
        }
        return new ArrayList<>(result);
    }

    private Map<String, List<String>> parseTerms(String value) {
        if (!StringUtils.hasText(value)) {
            return normalizeTerms(Map.of());
        }
        try {
            return normalizeTerms(objectMapper.readValue(
                    value,
                    new TypeReference<Map<String, List<String>>>() { }
            ));
        } catch (Exception ignored) {
            return normalizeTerms(Map.of());
        }
    }

    private List<String> parseRules(String value) {
        if (!StringUtils.hasText(value)) {
            return DEFAULT_RULES;
        }
        try {
            return normalizeRules(objectMapper.readValue(
                    value,
                    new TypeReference<List<String>>() { }
            ));
        } catch (Exception ignored) {
            return DEFAULT_RULES;
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new BizException("关键词组配置保存失败");
        }
    }

    private void requireCoreTerms(Map<String, List<String>> terms) {
        if (terms.getOrDefault("core", List.of()).isEmpty()) {
            throw new BizException("请至少填写一个核心词");
        }
    }

    private void ensureUniqueName(Long tenantId, Long excludeId, String name) {
        String sql = "SELECT COUNT(*) FROM keyword_group WHERE tenant_id = ? AND deleted = 0 AND lower(name) = lower(?)";
        List<Object> params = new ArrayList<>(List.of(tenantId, name));
        if (excludeId != null) {
            sql += " AND id != ?";
            params.add(excludeId);
        }
        Long count = jdbcTemplate.queryForObject(sql, Long.class, params.toArray());
        if (count != null && count > 0) {
            throw new BizException("词组名称已存在");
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
            throw new BizException("关键词组ID格式不正确");
        }
    }

    private String required(String value, String message, int maxLength) {
        if (!StringUtils.hasText(value)) {
            throw new BizException(message);
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BizException(message.replace("不能为空", "不能超过" + maxLength + "个字符"));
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

    private void requireRequest(KeywordGroupRequest request) {
        if (request == null) {
            throw new BizException("请填写关键词组配置");
        }
    }

    private void requireRequest(KeywordGroupPreviewRequest request) {
        if (request == null) {
            throw new BizException("请填写组合预览配置");
        }
    }

    private String normalizeStatus(String value) {
        String normalized = StringUtils.hasText(value) ? value.trim().toLowerCase(Locale.ROOT) : "draft";
        if (!List.of("draft", "active", "inactive").contains(normalized)) {
            throw new BizException("关键词组状态不正确");
        }
        return normalized;
    }

    private record Preview(
            List<String> keywords,
            List<String> questions,
            long keywordCount,
            long questionCount
    ) {
    }
}
