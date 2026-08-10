package com.lingque.geo.auth;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Resolves the current enterprise membership from the database instead of trusting stale JWT claims. */
@Component
public class AuthenticatedUserResolver {

  private final JdbcTemplate jdbc;

  public AuthenticatedUserResolver(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public Optional<Membership> resolve(Long userId, String username) {
    if (userId == null || username == null || username.isBlank()) return Optional.empty();
    List<Membership> rows = jdbc.query("""
        SELECT u.id, u.tenant_id, u.username, u.role
        FROM sys_user u
        LEFT JOIN tenant t ON t.id = u.tenant_id
        WHERE u.id = ? AND u.username = ? AND COALESCE(u.deleted, 0) = 0
          AND UPPER(COALESCE(u.status, '')) = 'ACTIVE'
          AND (
            UPPER(REPLACE(u.role, '-', '_')) = 'PLATFORM_ADMIN'
            OR (u.tenant_id IS NOT NULL AND COALESCE(t.deleted, 0) = 0 AND UPPER(COALESCE(t.status, '')) = 'ACTIVE')
          )
        """, (rs, rowNum) -> new Membership(
            rs.getLong("id"),
            rs.getObject("tenant_id", Long.class),
            rs.getString("username"),
            rs.getString("role")
        ), userId, username);
    return rows.stream().findFirst();
  }

  public record Membership(Long userId, Long tenantId, String username, String role) {}
}
