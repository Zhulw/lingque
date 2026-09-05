package com.lingque.geo.keyword.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.keyword.dto.KeywordQuestionDtos.KeywordExpandCandidate;
import com.lingque.geo.keyword.dto.KeywordQuestionDtos.KeywordExpandRequest;
import com.lingque.geo.keyword.dto.KeywordQuestionDtos.KeywordQuestionCsvImportResponse;
import com.lingque.geo.keyword.dto.KeywordQuestionDtos.KeywordQuestionItemRequest;
import com.lingque.geo.keyword.dto.KeywordQuestionDtos.KeywordQuestionItemResponse;
import com.lingque.geo.keyword.dto.KeywordQuestionDtos.KeywordQuestionSummaryResponse;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class KeywordQuestionService {

    private static final Set<String> ITEM_TYPES = Set.of("keyword", "question");
    private static final Set<String> STATUS_VALUES = Set.of("active", "inactive");
    private static final Set<String> TONES = Set.of("professional", "concise", "educational", "business");

    private final JdbcTemplate jdbcTemplate;
    private final AiGateway aiGateway;
    private final ObjectMapper objectMapper;

    public KeywordQuestionService(JdbcTemplate jdbcTemplate, AiGateway aiGateway, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.aiGateway = aiGateway;
        this.objectMapper = objectMapper;
    }

    public KeywordQuestionSummaryResponse summary() {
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

        Long questionCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM keyword_question_item
                WHERE tenant_id = ? AND deleted = 0 AND status = 'active' AND item_type = 'question'
                """, Long.class, tenantId);
        Long total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM keyword_question_item
                WHERE tenant_id = ? AND deleted = 0 AND status = 'active'
                """, Long.class, tenantId);
        List<String> clusters = jdbcTemplate.query("""
                SELECT cluster_name FROM keyword_question_item
                WHERE tenant_id = ? AND deleted = 0 AND status = 'active'
                  AND cluster_name IS NOT NULL AND cluster_name <> ''
                GROUP BY cluster_name ORDER BY COUNT(*) DESC LIMIT 10
                """, (rs, rowNum) -> rs.getString("cluster_name"), tenantId);

        return new KeywordQuestionSummaryResponse(
                total == null ? 0L : total,
                counts.getOrDefault("core", 0L),
                counts.getOrDefault("long_tail", 0L),
                questionCount == null ? 0L : questionCount,
                clusters.size(),
                counts,
                clusters
        );
    }

    public List<KeywordQuestionItemResponse> listItems(
            String itemType,
            String keywordType,
            String keyword,
            String status
    ) {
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
            params.add(normalizeItemType(itemType, null));
        }
        if (StringUtils.hasText(keywordType)) {
            sql.append(" AND keyword_type = ?");
            params.add(bounded(keywordType, 60, "词类"));
        }
        if (StringUtils.hasText(status)) {
            sql.append(" AND status = ?");
            params.add(normalizeStatus(status, null));
        }
        if (StringUtils.hasText(keyword)) {
            sql.append(" AND (text ILIKE ? OR cluster_name ILIKE ?)");
            String pattern = "%" + keyword.trim() + "%";
            params.add(pattern);
            params.add(pattern);
        }
        sql.append(" ORDER BY priority ASC, updated_at DESC LIMIT 500");
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> mapItem(rs), params.toArray());
    }

    public KeywordQuestionItemResponse createItem(KeywordQuestionItemRequest request) {
        Long tenantId = requireTenantId();
        requireRequest(request, "请填写关键词或问题");
        String text = required(request.text());
        ensureUniqueText(tenantId, null, text);
        Long id = IdWorker.getId();
        String itemType = normalizeItemType(request.itemType(), "keyword");
        String keywordType = bounded(request.keywordType(), 60, "词类");
        if (!StringUtils.hasText(keywordType)) {
            keywordType = "question".equals(itemType) ? "question" : "long_tail";
        }
        String questionType = "question".equals(itemType)
                ? bounded(request.questionType(), 80, "问题类型", "faq")
                : null;

        jdbcTemplate.update("""
                INSERT INTO keyword_question_item (
                    id, tenant_id, brand_profile_id, item_type, keyword_type, question_type,
                    text, normalized_text, intent, cluster_name, scenario, priority,
                    search_volume, competition, trend, status, source_type,
                    use_for_generation, use_for_diagnosis, use_for_recheck, expect_brand_mention,
                    source_template_id, remark, deleted, created_by, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, NOW(), NOW())
                """,
                id,
                tenantId,
                parseNullableLong(request.brandProfileId()),
                itemType,
                keywordType,
                questionType,
                text,
                bounded(request.normalizedText(), 500, "标准化词条", text.toLowerCase(Locale.ROOT)),
                optional(request.intent(), 80, "意图"),
                optional(request.clusterName(), 120, "主题"),
                optional(request.scenario(), 120, "使用场景", "GEO内容创作"),
                normalizePriority(request.priority()),
                normalizeSearchVolume(request.searchVolume()),
                request.competition(),
                request.trend(),
                normalizeStatus(request.status(), "active"),
                bounded(request.sourceType(), 40, "来源", "manual"),
                defaultBoolean(request.useForGeneration(), true),
                defaultBoolean(request.useForDiagnosis(), true),
                defaultBoolean(request.useForRecheck(), true),
                defaultBoolean(request.expectBrandMention(), false),
                parseNullableLong(request.sourceTemplateId()),
                optional(request.remark(), 2000, "备注"),
                UserContext.getUserId()
        );
        return getItem(String.valueOf(id));
    }

    public KeywordQuestionItemResponse updateItem(String idText, KeywordQuestionItemRequest request) {
        Long tenantId = requireTenantId();
        requireRequest(request, "请填写关键词或问题");
        Long id = parseRequiredLong(idText, "关键词问题ID格式不正确");
        getItem(idText);
        String text = required(request.text());
        ensureUniqueText(tenantId, id, text);
        String itemType = normalizeItemType(request.itemType(), "keyword");
        String keywordType = bounded(request.keywordType(), 60, "词类");
        if (!StringUtils.hasText(keywordType)) {
            keywordType = "question".equals(itemType) ? "question" : "long_tail";
        }
        String questionType = "question".equals(itemType)
                ? bounded(request.questionType(), 80, "问题类型", "faq")
                : null;

        jdbcTemplate.update("""
                UPDATE keyword_question_item
                SET brand_profile_id = ?, item_type = ?, keyword_type = ?, question_type = ?,
                    text = ?, normalized_text = ?, intent = ?, cluster_name = ?, scenario = ?,
                    priority = ?, search_volume = ?, competition = ?, trend = ?, status = ?,
                    source_type = ?, use_for_generation = ?, use_for_diagnosis = ?,
                    use_for_recheck = ?, expect_brand_mention = ?, source_template_id = ?,
                    remark = ?, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """,
                parseNullableLong(request.brandProfileId()),
                itemType,
                keywordType,
                questionType,
                text,
                bounded(request.normalizedText(), 500, "标准化词条", text.toLowerCase(Locale.ROOT)),
                optional(request.intent(), 80, "意图"),
                optional(request.clusterName(), 120, "主题"),
                optional(request.scenario(), 120, "使用场景", "GEO内容创作"),
                normalizePriority(request.priority()),
                normalizeSearchVolume(request.searchVolume()),
                request.competition(),
                request.trend(),
                normalizeStatus(request.status(), "active"),
                bounded(request.sourceType(), 40, "来源", "manual"),
                defaultBoolean(request.useForGeneration(), true),
                defaultBoolean(request.useForDiagnosis(), true),
                defaultBoolean(request.useForRecheck(), true),
                defaultBoolean(request.expectBrandMention(), false),
                parseNullableLong(request.sourceTemplateId()),
                optional(request.remark(), 2000, "备注"),
                id,
                tenantId
        );
        return getItem(idText);
    }

    public void deleteItem(String idText) {
        Long tenantId = requireTenantId();
        Long id = parseRequiredLong(idText, "关键词问题ID格式不正确");
        int updated = jdbcTemplate.update("""
                UPDATE keyword_question_item SET deleted = 1, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, id, tenantId);
        if (updated == 0) {
            throw new BizException("关键词或问题不存在");
        }
    }

    public KeywordQuestionItemResponse getItem(String idText) {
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
                """, (rs, rowNum) -> mapItem(rs), id, tenantId);
        if (rows.isEmpty()) {
            throw new BizException("关键词或问题不存在");
        }
        return rows.get(0);
    }

    @Transactional
    public KeywordQuestionCsvImportResponse importCsv(MultipartFile file) {
        Long tenantId = requireTenantId();
        Long userId = UserContext.getUserId();
        if (file == null || file.isEmpty()) {
            throw new BizException("请上传CSV文件");
        }
        String filename = StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "import.csv";
        if (!filename.toLowerCase().endsWith(".csv")) {
            throw new BizException("仅支持CSV文件");
        }
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new BizException("CSV文件大小不能超过10MB");
        }

        int total = 0;
        int imported = 0;
        int skipped = 0;
        try (InputStreamReader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .setIgnoreEmptyLines(true)
                     .setTrim(true)
                     .build()
                     .parse(reader)) {
            if (!parser.getHeaderMap().containsKey("text")) {
                throw new BizException("CSV必须包含 text 列");
            }
            for (CSVRecord row : parser) {
                total++;
                if (total > 10_000) {
                    throw new BizException("单次最多导入10000行");
                }
                String text = csv(row, "text");
                if (!StringUtils.hasText(text) || text.trim().length() > 500 || textExists(tenantId, text.trim())) {
                    skipped++;
                    continue;
                }
                String itemType = normalizeItemType(csv(row, "itemType"), "keyword");
                String keywordType = bounded(csv(row, "keywordType"), 60, "词类");
                if (!StringUtils.hasText(keywordType)) {
                    keywordType = "question".equals(itemType) ? "question" : "long_tail";
                }
                jdbcTemplate.update("""
                        INSERT INTO keyword_question_item (
                            id, tenant_id, item_type, keyword_type, question_type, text, normalized_text,
                            intent, cluster_name, scenario, priority, search_volume,
                            status, source_type, use_for_generation, use_for_diagnosis,
                            use_for_recheck, expect_brand_mention, deleted, created_by,
                            created_at, updated_at
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, 'active', 'csv_import',
                                  TRUE, TRUE, TRUE, FALSE, 0, ?, NOW(), NOW())
                        """,
                        IdWorker.getId(),
                        tenantId,
                        itemType,
                        keywordType,
                        bounded(csv(row, "questionType"), 80, "问题类型", "question".equals(itemType) ? "faq" : null),
                        text.trim(),
                        text.trim().toLowerCase(Locale.ROOT),
                        optional(csv(row, "intent"), 80, "意图"),
                        optional(csv(row, "clusterName"), 120, "主题"),
                        optional(csv(row, "scenario"), 120, "使用场景", "GEO内容创作"),
                        parsePriority(csv(row, "priority")),
                        userId
                );
                imported++;
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException("CSV解析失败：" + e.getMessage());
        }
        return new KeywordQuestionCsvImportResponse(total, imported, skipped);
    }

    public List<KeywordExpandCandidate> expand(KeywordExpandRequest request) {
        Long tenantId = requireTenantId();
        requireRequest(request, "请填写扩展参数");
        List<String> seeds = request.seedKeywords() == null ? List.of() : request.seedKeywords().stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .toList();
        if (seeds.isEmpty()) {
            throw new BizException("请输入至少一个种子关键词");
        }
        int count = request.count() == null ? 20 : Math.max(5, Math.min(50, request.count()));
        String tone = normalizeTone(request.tone());

        AiChatResponse result = aiGateway.invoke(
                tenantId,
                AiScenario.KEYWORD_EXPAND,
                new AiChatRequest(expandSystemPrompt(), expandUserPrompt(seeds, count, tone), Map.of("temperature", 0.7))
        );
        if (result.fallback()) {
            throw new BizException("AI关键词扩展暂不可用，请检查模型配置后重试");
        }
        return parseExpandResult(result.answer());
    }

    private List<KeywordExpandCandidate> parseExpandResult(String answer) {
        if (!StringUtils.hasText(answer)) {
            throw new BizException("AI未返回有效的关键词候选");
        }
        int start = answer.indexOf('[');
        int end = answer.lastIndexOf(']');
        if (start < 0 || end <= start) {
            throw new BizException("AI返回格式不正确，请重试");
        }
        try {
            List<Map<String, Object>> rows = objectMapper.readValue(
                    answer.substring(start, end + 1),
                    new TypeReference<List<Map<String, Object>>>() { }
            );
            List<KeywordExpandCandidate> candidates = new ArrayList<>();
            Set<String> seen = new LinkedHashSet<>();
            for (Map<String, Object> row : rows) {
                String text = stringValue(row.get("text"));
                if (!StringUtils.hasText(text) || text.trim().length() > 500) {
                    continue;
                }
                String normalizedText = text.trim();
                if (!seen.add(normalizedText.toLowerCase(Locale.ROOT))) {
                    continue;
                }
                String itemType = normalizeItemType(stringValue(row.get("itemType")), "keyword");
                candidates.add(new KeywordExpandCandidate(
                        normalizedText,
                        itemType,
                        bounded(stringValue(row.get("keywordType")), 60, "词类", "question".equals(itemType) ? "question" : "long_tail"),
                        optional(stringValue(row.get("intent")), 80, "意图"),
                        optional(stringValue(row.get("clusterName")), 120, "主题"),
                        optional(stringValue(row.get("scenario")), 120, "使用场景", "GEO内容创作"),
                        normalizePriority(intValue(row.get("priority"), 3))
                ));
            }
            if (candidates.isEmpty()) {
                throw new BizException("AI未返回有效的关键词候选");
            }
            return candidates;
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException("AI返回格式解析失败，请重试");
        }
    }

    private KeywordQuestionItemResponse mapItem(ResultSet rs) throws SQLException {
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

    private String expandSystemPrompt() {
        return """
                你是灵雀GEO平台的关键词研究助手。基于种子词生成真实、明确、可用于内容创作和AI可见度监测的中文关键词及用户问题。
                只输出JSON数组。字段为text、itemType、keywordType、intent、clusterName、scenario、priority。
                itemType只能是keyword或question；不得编造品牌事实、搜索量或业务能力。
                """;
    }

    private String expandUserPrompt(List<String> seeds, int count, String tone) {
        String toneText = switch (tone) {
            case "concise" -> "简洁直接";
            case "educational" -> "科普解释";
            case "business" -> "商务转化";
            default -> "专业可信";
        };
        return "种子词：%s\n生成数量：%d\n表达风格：%s\n覆盖同义词、长尾词、对比问题和决策问题。"
                .formatted(String.join("、", seeds), count, toneText);
    }

    private void ensureUniqueText(Long tenantId, Long excludeId, String text) {
        String sql = "SELECT COUNT(*) FROM keyword_question_item WHERE tenant_id = ? AND deleted = 0 AND lower(text) = lower(?)";
        List<Object> params = new ArrayList<>(List.of(tenantId, text));
        if (excludeId != null) {
            sql += " AND id != ?";
            params.add(excludeId);
        }
        Long count = jdbcTemplate.queryForObject(sql, Long.class, params.toArray());
        if (count != null && count > 0) {
            throw new BizException("已存在相同的关键词或问题");
        }
    }

    private boolean textExists(Long tenantId, String text) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM keyword_question_item WHERE tenant_id = ? AND deleted = 0 AND lower(text) = lower(?)",
                Long.class,
                tenantId,
                text
        );
        return count != null && count > 0;
    }

    private Long requireTenantId() {
        Long tenantId = UserContext.getTenantId();
        if (tenantId == null) {
            throw new BizException("未获取到租户信息");
        }
        return tenantId;
    }

    private String required(String value) {
        if (!StringUtils.hasText(value)) {
            throw new BizException("关键词或问题不能为空");
        }
        String normalized = value.trim();
        if (normalized.length() > 500) {
            throw new BizException("关键词或问题不能超过500个字符");
        }
        return normalized;
    }

    private String normalizeItemType(String value, String fallback) {
        String normalized = StringUtils.hasText(value) ? value.trim().toLowerCase(Locale.ROOT) : fallback;
        if (normalized == null || !ITEM_TYPES.contains(normalized)) {
            throw new BizException("资产类型只能是 keyword 或 question");
        }
        return normalized;
    }

    private String normalizeStatus(String value, String fallback) {
        String normalized = StringUtils.hasText(value) ? value.trim().toLowerCase(Locale.ROOT) : fallback;
        if (normalized == null || !STATUS_VALUES.contains(normalized)) {
            throw new BizException("词条状态只能是 active 或 inactive");
        }
        return normalized;
    }

    private String normalizeTone(String value) {
        String normalized = StringUtils.hasText(value) ? value.trim().toLowerCase(Locale.ROOT) : "professional";
        if (!TONES.contains(normalized)) {
            throw new BizException("扩展风格不正确");
        }
        return normalized;
    }

    private int normalizePriority(Integer value) {
        int priority = value == null ? 3 : value;
        if (priority < 1 || priority > 5) {
            throw new BizException("优先级必须是1到5");
        }
        return priority;
    }

    private long normalizeSearchVolume(Long value) {
        long searchVolume = value == null ? 0L : value;
        if (searchVolume < 0) {
            throw new BizException("搜索量不能小于0");
        }
        return searchVolume;
    }

    private String bounded(String value, int maxLength, String label) {
        return bounded(value, maxLength, label, null);
    }

    private String bounded(String value, int maxLength, String label, String fallback) {
        if (!StringUtils.hasText(value)) {
            return fallback;
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BizException(label + "不能超过" + maxLength + "个字符");
        }
        return normalized;
    }

    private String optional(String value, int maxLength, String label) {
        return bounded(value, maxLength, label, null);
    }

    private String optional(String value, int maxLength, String label, String fallback) {
        return bounded(value, maxLength, label, fallback);
    }

    private void requireRequest(Object request, String message) {
        if (request == null) {
            throw new BizException(message);
        }
    }

    private boolean defaultBoolean(Boolean value, boolean fallback) {
        return value == null ? fallback : value;
    }

    private Long parseNullableLong(String value) {
        return StringUtils.hasText(value) ? parseRequiredLong(value, "ID格式不正确") : null;
    }

    private Long parseRequiredLong(String value, String message) {
        try {
            return Long.valueOf(value);
        } catch (Exception e) {
            throw new BizException(message);
        }
    }

    private String objectId(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);
        return value == null ? null : String.valueOf(value);
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private int intValue(Object value, int fallback) {
        return value instanceof Number number ? number.intValue() : fallback;
    }

    private int parsePriority(String value) {
        try {
            return Math.max(1, Math.min(5, Integer.parseInt(value)));
        } catch (Exception ignored) {
            return 3;
        }
    }

    private String csv(CSVRecord record, String header) {
        return record != null && record.isMapped(header) ? record.get(header) : null;
    }
}
