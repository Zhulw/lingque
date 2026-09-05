package com.lingque.geo.user.dto;

import jakarta.validation.constraints.Email;

public record UserUpdateRequest(
    Long tenantId,
    @Email(message = "邮箱格式不正确")
    String email,
    String phone,
    String realName,
    String role,
    String status
) {
}
