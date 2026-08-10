package com.lingque.geo.customer.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerSupportService {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;

    public CustomerSupportService(JdbcTemplate jdbcTemplate, TenantGuard tenantGuard) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
    }

    public record TicketRequest(
            @NotBlank @Size(max = 160) String subject,
            @Size(max = 32) String category,
            @Size(max = 16) String priority,
            @NotBlank @Size(max = 4000) String description,
            @Size(max = 500) String pageUrl) {}

    public record TicketReplyRequest(
            @NotBlank @Size(max = 24) String status,
            @Size(max = 4000) String reply) {}

    public record TicketItem(
            long id,
            long tenantId,
            String tenantName,
            String subject,
            String category,
            String priority,
            String description,
            String pageUrl,
            String status,
            String serviceReply,
            String createdAt,
            String repliedAt) {}

    @Transactional
    public TicketItem create(TicketRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        String category = normalize(request.category(), List.of("product", "data", "billing", "training", "other"), "product");
        String priority = normalize(request.priority(), List.of("low", "normal", "high", "urgent"), "normal");
        Long id = jdbcTemplate.queryForObject("""
                INSERT INTO customer_support_ticket
                    (tenant_id, user_id, subject, category, priority, description, page_url)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """, Long.class, tenantId, userId, request.subject().trim(), category, priority,
                request.description().trim(), blankToNull(request.pageUrl()));
        return findTenantTicket(tenantId, id);
    }

    public List<TicketItem> listForCurrentTenant() {
        Long tenantId = tenantGuard.requireTenantId();
        return jdbcTemplate.query(baseSelect() + " WHERE t.tenant_id = ? ORDER BY t.created_at DESC LIMIT 100",
                (rs, rowNum) -> map(rs), tenantId);
    }

    public List<TicketItem> listForPlatform(String status) {
        tenantGuard.requirePlatformAdmin();
        String normalized = blankToNull(status);
        if (normalized == null) {
            return jdbcTemplate.query(baseSelect() + " ORDER BY CASE t.priority WHEN 'urgent' THEN 0 WHEN 'high' THEN 1 ELSE 2 END, t.created_at ASC LIMIT 300",
                    (rs, rowNum) -> map(rs));
        }
        return jdbcTemplate.query(baseSelect() + " WHERE t.status = ? ORDER BY CASE t.priority WHEN 'urgent' THEN 0 WHEN 'high' THEN 1 ELSE 2 END, t.created_at ASC LIMIT 300",
                (rs, rowNum) -> map(rs), normalized.toLowerCase(Locale.ROOT));
    }

    @Transactional
    public TicketItem reply(long id, TicketReplyRequest request) {
        tenantGuard.requirePlatformAdmin();
        String status = normalize(request.status(), List.of("open", "processing", "waiting_customer", "resolved", "closed"), "processing");
        int changed = jdbcTemplate.update("""
                UPDATE customer_support_ticket
                SET status = ?, service_reply = ?, replied_by = ?, replied_at = NOW(), updated_at = NOW()
                WHERE id = ?
                """, status, blankToNull(request.reply()), tenantGuard.requireUserId(), id);
        if (changed == 0) throw new BizException("工单不存在");
        return jdbcTemplate.queryForObject(baseSelect() + " WHERE t.id = ?", (rs, rowNum) -> map(rs), id);
    }

    private TicketItem findTenantTicket(Long tenantId, Long id) {
        List<TicketItem> rows = jdbcTemplate.query(baseSelect() + " WHERE t.tenant_id = ? AND t.id = ?",
                (rs, rowNum) -> map(rs), tenantId, id);
        if (rows.isEmpty()) throw new BizException("工单不存在");
        return rows.getFirst();
    }

    private String baseSelect() {
        return """
                SELECT t.*, COALESCE(te.name, '客户租户') AS tenant_name
                FROM customer_support_ticket t
                LEFT JOIN tenant te ON te.id = t.tenant_id
                """;
    }

    private TicketItem map(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new TicketItem(
                rs.getLong("id"), rs.getLong("tenant_id"), rs.getString("tenant_name"),
                rs.getString("subject"), rs.getString("category"), rs.getString("priority"),
                rs.getString("description"), rs.getString("page_url"), rs.getString("status"),
                rs.getString("service_reply"), time(rs.getTimestamp("created_at")), time(rs.getTimestamp("replied_at")));
    }

    private String time(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant().atOffset(OffsetDateTime.now().getOffset()).format(DATE_FORMAT);
    }

    private String normalize(String value, List<String> allowed, String fallback) {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        return allowed.contains(normalized) ? normalized : fallback;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
