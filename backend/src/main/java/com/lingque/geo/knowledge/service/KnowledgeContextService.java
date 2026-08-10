package com.lingque.geo.knowledge.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.knowledge.dto.KnowledgeContextDtos.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class KnowledgeContextService {

    private static final List<String> REQUIRED_CATEGORIES =
            List.of("company", "product", "case", "proof", "faq", "term");

    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;

    public KnowledgeContextService(JdbcTemplate jdbcTemplate, TenantGuard tenantGuard) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
    }

    public KnowledgeContextResponse buildContext(String scene, String keyword, Integer limit) {
        Long tenantId = tenantGuard.requireTenantId();
        String normalizedScene = normalizeScene(scene);
        String normalizedKeyword = trimToEmpty(keyword);
        int safeLimit = sanitizeLimit(limit);

        BrandProfileContext brandProfile = loadBrandProfile(tenantId);
        Map<String, Long> categoryCounts = loadCategoryCounts(tenantId);
        long total = categoryCounts.values().stream().mapToLong(Long::longValue).sum();
        int completeness = calculateCompleteness(categoryCounts);

        List<ItemRow> candidates = loadActiveItems(tenantId);
        List<ItemRow> selected = candidates.stream()
                .sorted((a, b) -> Integer.compare(
                        scoreItem(b, normalizedScene, normalizedKeyword),
                        scoreItem(a, normalizedScene, normalizedKeyword)
                ))
                .limit(safeLimit)
                .toList();

        List<KnowledgeItemContext> knowledgeItems = selected.stream()
                .map(item -> new KnowledgeItemContext(
                        item.id(),
                        item.category(),
                        item.title(),
                        item.content(),
                        item.sourceType(),
                        item.sourceName(),
                        item.confidenceScore(),
                        item.sortOrder(),
                        loadEvidences(tenantId, item.id())
                ))
                .toList();

        return new KnowledgeContextResponse(
                normalizedScene,
                normalizedKeyword,
                safeLimit,
                brandProfile,
                new KnowledgeSummaryContext(total, categoryCounts, completeness),
                knowledgeItems,
                buildMissingHints(categoryCounts, brandProfile),
                buildUsageGuidelines(normalizedScene)
        );
    }

    private BrandProfileContext loadBrandProfile(Long tenantId) {
        String sql = """
                SELECT id, brand_name, company_name, website, industry, main_products,
                       target_customers, core_advantages, competitors, brand_tone,
                       forbidden_words, logo_url
                FROM brand_profile
                WHERE tenant_id = ?
                ORDER BY updated_at DESC
                LIMIT 1
                """;

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, tenantId);
        if (rows.isEmpty()) {
            return null;
        }

        Map<String, Object> row = rows.get(0);
        return new BrandProfileContext(
                str(row.get("id")),
                str(row.get("brand_name")),
                str(row.get("company_name")),
                str(row.get("website")),
                str(row.get("industry")),
                str(row.get("main_products")),
                str(row.get("target_customers")),
                str(row.get("core_advantages")),
                str(row.get("competitors")),
                str(row.get("brand_tone")),
                str(row.get("forbidden_words")),
                str(row.get("logo_url"))
        );
    }

    private Map<String, Long> loadCategoryCounts(Long tenantId) {
        String sql = """
                SELECT category, COUNT(*) AS cnt
                FROM brand_knowledge_item
                WHERE tenant_id = ?
                  AND deleted = 0
                  AND status = 'active'
                GROUP BY category
                """;

        Map<String, Long> counts = new LinkedHashMap<>();
        for (String category : REQUIRED_CATEGORIES) {
            counts.put(category, 0L);
        }

        for (Map<String, Object> row : jdbcTemplate.queryForList(sql, tenantId)) {
            String category = str(row.get("category"));
            if (!category.isBlank()) {
                counts.put(category, longValue(row.get("cnt")));
            }
        }

        return counts;
    }

    private List<ItemRow> loadActiveItems(Long tenantId) {
        String sql = """
                SELECT id, category, title, content, source_type, source_name,
                       confidence_score, sort_order, governance_status,
                       (review_due_at IS NULL OR review_due_at >= NOW()) AS review_current
                FROM brand_knowledge_item
                WHERE tenant_id = ?
                  AND deleted = 0
                  AND status = 'active'
                ORDER BY sort_order ASC, updated_at DESC
                LIMIT 200
                """;

        return jdbcTemplate.queryForList(sql, tenantId).stream()
                .map(row -> new ItemRow(
                        str(row.get("id")),
                        str(row.get("category")),
                        str(row.get("title")),
                        str(row.get("content")),
                        str(row.get("source_type")),
                        str(row.get("source_name")),
                        decimalValue(row.get("confidence_score")),
                        intValue(row.get("sort_order")),
                        str(row.get("governance_status")),
                        Boolean.TRUE.equals(row.get("review_current"))
                ))
                .toList();
    }

    private List<EvidenceContext> loadEvidences(Long tenantId, String knowledgeItemId) {
        String sql = """
                SELECT r.id,
                       r.asset_id,
                       a.file_id,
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
                       f.file_type
                FROM brand_knowledge_asset_relation r
                JOIN brand_knowledge_asset a
                  ON a.id = r.asset_id
                 AND a.tenant_id = r.tenant_id
                 AND a.deleted = 0
                LEFT JOIN file_record f
                  ON f.id = a.file_id
                 AND f.tenant_id = r.tenant_id
                 AND f.deleted = 0
                WHERE r.tenant_id = ?
                  AND r.knowledge_item_id = ?
                  AND r.deleted = false
                ORDER BY r.evidence_strength DESC, r.created_at DESC
                LIMIT 20
                """;

        return jdbcTemplate.queryForList(sql, tenantId, Long.valueOf(knowledgeItemId)).stream()
                .map(row -> new EvidenceContext(
                        str(row.get("id")),
                        str(row.get("asset_id")),
                        str(row.get("file_id")),
                        str(row.get("relation_type")),
                        intValue(row.get("evidence_strength")),
                        str(row.get("quote_text")),
                        intValue(row.get("page_no")),
                        str(row.get("remark")),
                        str(row.get("asset_title")),
                        str(row.get("asset_type")),
                        str(row.get("file_name")),
                        str(row.get("original_name")),
                        str(row.get("file_url")),
                        longValue(row.get("file_size")),
                        str(row.get("file_type"))
                ))
                .toList();
    }

    private int scoreItem(ItemRow item, String scene, String keyword) {
        int score = 0;

        score += categoryPriority(scene, item.category()) * 20;

        // BTP verified facts are preferred by every AI workflow. Unreviewed facts remain
        // available for backwards compatibility, but can no longer outrank approved truth.
        if ("verified".equals(item.governanceStatus())) {
            score += item.reviewCurrent() ? 140 : -80;
        } else if ("rejected".equals(item.governanceStatus())) {
            score -= 120;
        }

        if (item.confidenceScore() != null) {
            score += Math.min(100, item.confidenceScore().intValue()) / 5;
        }

        if (item.sortOrder() != null) {
            score -= Math.max(0, item.sortOrder());
        }

        if (!keyword.isBlank()) {
            String text = (item.title() + " " + item.content() + " " + item.category()).toLowerCase(Locale.ROOT);
            String lowerKeyword = keyword.toLowerCase(Locale.ROOT);

            if (Objects.toString(item.title(), "").toLowerCase(Locale.ROOT).contains(lowerKeyword)) {
                score += 80;
            }
            if (Objects.toString(item.content(), "").toLowerCase(Locale.ROOT).contains(lowerKeyword)) {
                score += 50;
            }
            if (text.contains(lowerKeyword)) {
                score += 20;
            }
        }

        return score;
    }

    private int categoryPriority(String scene, String category) {
        List<String> order = switch (scene) {
            case "article_generation" -> List.of("product", "case", "proof", "faq", "company", "term");
            case "visibility_diagnosis" -> List.of("company", "product", "proof", "faq", "case", "term");
            case "website_publish" -> List.of("company", "product", "case", "proof", "faq", "term");
            case "recheck" -> List.of("proof", "case", "product", "faq", "company", "term");
            default -> List.of("company", "product", "case", "proof", "faq", "term");
        };

        int index = order.indexOf(category);
        return index < 0 ? 0 : order.size() - index;
    }

    private List<String> buildMissingHints(Map<String, Long> categoryCounts, BrandProfileContext brandProfile) {
        List<String> hints = new ArrayList<>();

        if (brandProfile == null) {
            hints.add("尚未创建品牌档案，AI 上下文缺少品牌名称、公司主体、行业和核心服务。");
        } else {
            if (isBlank(brandProfile.mainProducts())) {
                hints.add("品牌档案缺少核心产品 / 服务，建议补充后再用于内容生成。");
            }
            if (isBlank(brandProfile.coreAdvantages())) {
                hints.add("品牌档案缺少核心优势，AI 输出的差异化表达会偏弱。");
            }
            if (isBlank(brandProfile.forbiddenWords())) {
                hints.add("品牌档案缺少禁用词 / 风险表达，建议补充以降低合规风险。");
            }
        }

        if (categoryCounts.getOrDefault("company", 0L) == 0) {
            hints.add("缺少企业与品牌类知识项。");
        }
        if (categoryCounts.getOrDefault("product", 0L) == 0) {
            hints.add("缺少产品与服务类知识项。");
        }
        if (categoryCounts.getOrDefault("case", 0L) == 0) {
            hints.add("缺少客户案例类知识项。");
        }
        if (categoryCounts.getOrDefault("proof", 0L) == 0) {
            hints.add("缺少资质与证明类知识项。");
        }
        if (categoryCounts.getOrDefault("faq", 0L) == 0) {
            hints.add("缺少 FAQ 类知识项。");
        }

        return hints;
    }

    private List<String> buildUsageGuidelines(String scene) {
        List<String> base = new ArrayList<>();
        base.add("AI 输出必须优先遵循 brandProfile 和 knowledgeItems 中的企业事实。");
        base.add("不得编造未在知识库中出现的资质、数据、客户名称、承诺和效果。");
        base.add("涉及能力边界、案例、资质时，应优先引用带 evidences 的知识项。");

        switch (scene) {
            case "article_generation" -> base.add("文章生成场景应优先使用产品服务、客户案例、资质证明和 FAQ。");
            case "visibility_diagnosis" -> base.add("可见度诊断场景应优先使用品牌定位、核心业务、竞品和高频问答。");
            case "website_publish" -> base.add("官网知识站场景应优先使用企业介绍、产品服务、案例、资质和 FAQ。");
            case "recheck" -> base.add("回测诊断场景应重点检查文章内容是否覆盖产品事实、资质事实和案例事实。");
            default -> base.add("通用场景应保持事实准确、表达克制、避免过度营销。");
        }

        return base;
    }

    private int calculateCompleteness(Map<String, Long> categoryCounts) {
        int covered = 0;
        for (String category : REQUIRED_CATEGORIES) {
            if (categoryCounts.getOrDefault(category, 0L) > 0) {
                covered++;
            }
        }
        return Math.min(100, Math.round(covered * 100f / REQUIRED_CATEGORIES.size()));
    }

    private int sanitizeLimit(Integer limit) {
        if (limit == null) {
            return 8;
        }
        return Math.max(1, Math.min(20, limit));
    }

    private String normalizeScene(String scene) {
        String value = trimToEmpty(scene);
        if (value.isBlank()) {
            return "general";
        }

        return switch (value) {
            case "article_generation", "visibility_diagnosis", "website_publish", "recheck", "general" -> value;
            default -> "general";
        };
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String str(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private Integer intValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        return Integer.valueOf(String.valueOf(value));
    }

    private Long longValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.valueOf(String.valueOf(value));
    }

    private BigDecimal decimalValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        return new BigDecimal(String.valueOf(value));
    }

    private record ItemRow(
            String id,
            String category,
            String title,
            String content,
            String sourceType,
            String sourceName,
            BigDecimal confidenceScore,
            Integer sortOrder,
            String governanceStatus,
            boolean reviewCurrent
    ) {
    }
}
