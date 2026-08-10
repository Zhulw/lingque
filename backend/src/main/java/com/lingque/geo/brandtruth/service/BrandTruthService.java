package com.lingque.geo.brandtruth.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.brandtruth.dto.BrandTruthDtos.Claim;
import com.lingque.geo.brandtruth.dto.BrandTruthDtos.ReviewRecord;
import com.lingque.geo.brandtruth.dto.BrandTruthDtos.ReviewRequest;
import com.lingque.geo.brandtruth.dto.BrandTruthDtos.Summary;
import com.lingque.geo.common.exception.BizException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class BrandTruthService {

    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;
    private final BrandTruthScoreCalculator scoreCalculator;

    public BrandTruthService(JdbcTemplate jdbcTemplate, TenantGuard tenantGuard,
                             BrandTruthScoreCalculator scoreCalculator) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
        this.scoreCalculator = scoreCalculator;
    }

    public Summary summary() {
        Long tenantId = tenantGuard.requireTenantId();
        Map<String, Object> row = jdbcTemplate.queryForMap("""
                SELECT COUNT(*) AS total,
                       COUNT(*) FILTER (WHERE governance_status = 'verified'
                           AND (review_due_at IS NULL OR review_due_at >= NOW())) AS verified,
                       COUNT(*) FILTER (WHERE governance_status = 'pending_review') AS pending,
                       COUNT(*) FILTER (WHERE review_due_at IS NOT NULL AND review_due_at < NOW()) AS overdue,
                       COUNT(*) FILTER (WHERE EXISTS (
                           SELECT 1 FROM brand_knowledge_asset_relation r
                           WHERE r.tenant_id = brand_knowledge_item.tenant_id
                             AND r.knowledge_item_id = brand_knowledge_item.id AND r.deleted = false
                       )) AS evidence_backed,
                       COUNT(*) FILTER (WHERE risk_level = 'critical') AS critical_risk,
                       COUNT(*) FILTER (WHERE EXISTS (
                           SELECT 1 FROM brand_knowledge_item other
                           WHERE other.tenant_id = brand_knowledge_item.tenant_id
                             AND other.deleted = 0 AND other.status = 'active'
                             AND other.id <> brand_knowledge_item.id
                             AND LOWER(TRIM(other.title)) = LOWER(TRIM(brand_knowledge_item.title))
                             AND md5(other.content) <> md5(brand_knowledge_item.content)
                       )) AS conflicts
                FROM brand_knowledge_item
                WHERE tenant_id = ? AND deleted = 0 AND status = 'active'
                """, tenantId);
        return scoreCalculator.calculate(new BrandTruthScoreCalculator.Input(
                number(row, "total"), number(row, "verified"), number(row, "pending"),
                number(row, "overdue"), number(row, "evidence_backed"),
                number(row, "critical_risk"), number(row, "conflicts")));
    }

    public List<Claim> list(String governanceStatus, String riskLevel, String keyword) {
        Long tenantId = tenantGuard.requireTenantId();
        StringBuilder sql = new StringBuilder("""
                SELECT k.id, k.category, k.title, k.content, k.source_name, k.source_url,
                       k.confidence_score, k.status, k.governance_status, k.risk_level,
                       k.market_scope, k.locale, k.owner_user_id, owner.real_name AS owner_name,
                       k.verified_by, verifier.real_name AS verifier_name, k.verified_at,
                       k.review_due_at, k.citation_count, k.updated_at,
                       (SELECT COUNT(*) FROM brand_knowledge_asset_relation r
                        WHERE r.tenant_id = k.tenant_id AND r.knowledge_item_id = k.id AND r.deleted = false) AS evidence_count,
                       EXISTS (SELECT 1 FROM brand_knowledge_item other
                        WHERE other.tenant_id = k.tenant_id AND other.deleted = 0 AND other.status = 'active'
                          AND other.id <> k.id AND LOWER(TRIM(other.title)) = LOWER(TRIM(k.title))
                          AND md5(other.content) <> md5(k.content)) AS conflict
                FROM brand_knowledge_item k
                LEFT JOIN sys_user owner ON owner.id = k.owner_user_id AND owner.tenant_id = k.tenant_id AND owner.deleted = 0
                LEFT JOIN sys_user verifier ON verifier.id = k.verified_by AND verifier.tenant_id = k.tenant_id AND verifier.deleted = 0
                WHERE k.tenant_id = ? AND k.deleted = 0 AND k.status = 'active'
                """);
        List<Object> params = new ArrayList<>();
        params.add(tenantId);
        if (StringUtils.hasText(governanceStatus)) {
            sql.append(" AND k.governance_status = ?");
            params.add(governanceStatus.trim().toLowerCase(Locale.ROOT));
        }
        if (StringUtils.hasText(riskLevel)) {
            sql.append(" AND k.risk_level = ?");
            params.add(riskLevel.trim().toLowerCase(Locale.ROOT));
        }
        if (StringUtils.hasText(keyword)) {
            sql.append(" AND (k.title ILIKE ? OR k.content ILIKE ?)");
            params.add("%" + keyword.trim() + "%");
            params.add("%" + keyword.trim() + "%");
        }
        sql.append(" ORDER BY CASE k.risk_level WHEN 'critical' THEN 1 WHEN 'high' THEN 2 WHEN 'medium' THEN 3 ELSE 4 END, k.updated_at DESC LIMIT 300");
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new Claim(
                String.valueOf(rs.getLong("id")), rs.getString("category"), rs.getString("title"),
                rs.getString("content"), rs.getString("source_name"), rs.getString("source_url"),
                rs.getBigDecimal("confidence_score"), rs.getString("status"), rs.getString("governance_status"),
                rs.getString("risk_level"), rs.getString("market_scope"), rs.getString("locale"),
                textId(rs.getObject("owner_user_id")), rs.getString("owner_name"),
                textId(rs.getObject("verified_by")), rs.getString("verifier_name"),
                textTime(rs.getObject("verified_at")), textTime(rs.getObject("review_due_at")),
                rs.getLong("evidence_count"), rs.getLong("citation_count"), rs.getBoolean("conflict"),
                textTime(rs.getObject("updated_at"))
        ), params.toArray());
    }

    @Transactional
    public Claim submit(String idText, ReviewRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long id = claimId(idText, tenantId);
        String from = currentStatus(id, tenantId);
        updateGovernanceMetadata(id, tenantId, request);
        jdbcTemplate.update("""
                UPDATE brand_knowledge_item SET governance_status = 'pending_review', updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, id, tenantId);
        record(id, tenantId, "submit", from, "pending_review", request == null ? null : request.note());
        return claim(id, tenantId);
    }

    @Transactional
    public Claim verify(String idText, ReviewRequest request) {
        tenantGuard.requireTenantAdmin();
        Long tenantId = tenantGuard.requireTenantId();
        Long id = claimId(idText, tenantId);
        String from = currentStatus(id, tenantId);
        int validDays = request != null && request.validDays() != null
                ? Math.max(30, Math.min(request.validDays(), 730)) : 180;
        updateGovernanceMetadata(id, tenantId, request);
        jdbcTemplate.update("""
                UPDATE brand_knowledge_item
                SET governance_status = 'verified', verified_by = ?, verified_at = NOW(),
                    review_due_at = NOW() + (? * INTERVAL '1 day'), updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, tenantGuard.requireUserId(), validDays, id, tenantId);
        record(id, tenantId, "verify", from, "verified", request == null ? null : request.note());
        return claim(id, tenantId);
    }

    @Transactional
    public Claim reject(String idText, ReviewRequest request) {
        tenantGuard.requireTenantAdmin();
        Long tenantId = tenantGuard.requireTenantId();
        Long id = claimId(idText, tenantId);
        String note = request == null ? null : request.note();
        if (!StringUtils.hasText(note)) throw new BizException("驳回时必须填写原因");
        String from = currentStatus(id, tenantId);
        jdbcTemplate.update("""
                UPDATE brand_knowledge_item SET governance_status = 'rejected', verified_by = NULL,
                    verified_at = NULL, review_due_at = NULL, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, id, tenantId);
        record(id, tenantId, "reject", from, "rejected", note.trim());
        return claim(id, tenantId);
    }

    public List<ReviewRecord> history(String idText) {
        Long tenantId = tenantGuard.requireTenantId();
        Long id = claimId(idText, tenantId);
        return jdbcTemplate.query("""
                SELECT r.id, r.action, r.from_status, r.to_status, r.note, u.real_name, r.created_at
                FROM brand_truth_review_record r
                LEFT JOIN sys_user u ON u.id = r.operator_user_id AND u.tenant_id = r.tenant_id AND u.deleted = 0
                WHERE r.tenant_id = ? AND r.knowledge_item_id = ?
                ORDER BY r.created_at DESC LIMIT 100
                """, (rs, rowNum) -> new ReviewRecord(String.valueOf(rs.getLong("id")), rs.getString("action"),
                rs.getString("from_status"), rs.getString("to_status"), rs.getString("note"),
                rs.getString("real_name"), textTime(rs.getObject("created_at"))), tenantId, id);
    }

    private void updateGovernanceMetadata(Long id, Long tenantId, ReviewRequest request) {
        String risk = allowedOptional(request == null ? null : request.riskLevel(),
                List.of("low", "medium", "high", "critical"));
        String scope = cleanOptional(request == null ? null : request.marketScope(), 120);
        String locale = cleanOptional(request == null ? null : request.locale(), 32);
        jdbcTemplate.update("""
                UPDATE brand_knowledge_item SET risk_level = COALESCE(?, risk_level),
                    market_scope = COALESCE(?, market_scope), locale = COALESCE(?, locale),
                    owner_user_id = COALESCE(owner_user_id, ?), updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, risk, scope, locale, tenantGuard.requireUserId(), id, tenantId);
    }

    private void record(Long id, Long tenantId, String action, String from, String to, String note) {
        jdbcTemplate.update("""
                INSERT INTO brand_truth_review_record
                    (id, tenant_id, knowledge_item_id, action, from_status, to_status, note, operator_user_id, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW())
                """, IdWorker.getId(), tenantId, id, action, from, to,
                StringUtils.hasText(note) ? note.trim() : null, UserContext.getUserId());
    }

    private Claim claim(Long id, Long tenantId) {
        return list(null, null, null).stream().filter(item -> item.id().equals(String.valueOf(id)))
                .findFirst().orElseThrow(() -> new BizException("品牌事实不存在"));
    }

    private Long claimId(String text, Long tenantId) {
        try {
            Long id = Long.valueOf(text);
            Integer count = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*) FROM brand_knowledge_item
                    WHERE id = ? AND tenant_id = ? AND deleted = 0 AND status = 'active'
                    """, Integer.class, id, tenantId);
            if (count == null || count == 0) throw new BizException("品牌事实不存在");
            return id;
        } catch (NumberFormatException error) {
            throw new BizException("品牌事实ID格式不正确");
        }
    }

    private String currentStatus(Long id, Long tenantId) {
        return jdbcTemplate.queryForObject("""
                SELECT governance_status FROM brand_knowledge_item WHERE id = ? AND tenant_id = ?
                """, String.class, id, tenantId);
    }

    private long number(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private String textId(Object value) { return value == null ? null : String.valueOf(value); }
    private String textTime(Object value) { return value == null ? null : String.valueOf(value); }
    private String cleanOptional(String value, int max) {
        if (!StringUtils.hasText(value)) return null;
        String result = value.trim();
        return result.length() > max ? result.substring(0, max) : result;
    }
    private String allowedOptional(String value, List<String> options) {
        if (!StringUtils.hasText(value)) return null;
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return options.contains(normalized) ? normalized : null;
    }
}
