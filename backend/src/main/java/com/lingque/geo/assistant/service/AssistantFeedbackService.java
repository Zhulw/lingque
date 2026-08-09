package com.lingque.geo.assistant.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AssistantFeedbackService {

    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;

    public AssistantFeedbackService(JdbcTemplate jdbcTemplate, TenantGuard tenantGuard) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
    }

    public void save(FeedbackRequest request) {
        if (request == null) throw new BizException("反馈内容不能为空");
        String rating = String.valueOf(request.rating()).trim().toLowerCase(Locale.ROOT);
        if (!rating.equals("helpful") && !rating.equals("unhelpful")) {
            throw new BizException("反馈类型无效");
        }
        String message = truncate(request.message(), 2000);
        if (!StringUtils.hasText(message)) throw new BizException("待评价回复不能为空");
        jdbcTemplate.update("""
                INSERT INTO assistant_feedback
                (tenant_id, user_id, session_id, rating, message, question, page_url, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                tenantGuard.requireTenantId(), tenantGuard.requireUserId(), truncate(request.sessionId(), 120),
                rating, message, truncate(request.question(), 1000), truncate(request.pageUrl(), 500), LocalDateTime.now());
    }

    private String truncate(String value, int max) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max);
    }

    public record FeedbackRequest(String sessionId, String rating, String message, String question, String pageUrl) {}
}
