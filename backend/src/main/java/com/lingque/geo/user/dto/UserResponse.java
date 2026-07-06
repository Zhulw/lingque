package com.lingque.geo.user.dto;

import com.lingque.geo.user.entity.SysUserEntity;
import java.time.OffsetDateTime;

public record UserResponse(
    Long id,
    Long tenantId,
    String username,
    String email,
    String phone,
    String realName,
    String role,
    String status,
    OffsetDateTime lastLoginAt,
    OffsetDateTime createdAt
) {
  public static UserResponse from(SysUserEntity entity) {
    return new UserResponse(
        entity.id,
        entity.tenantId,
        entity.username,
        entity.email,
        entity.phone,
        entity.realName,
        entity.role,
        entity.status,
        entity.lastLoginAt,
        entity.createdAt
    );
  }
}
