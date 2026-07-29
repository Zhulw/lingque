package com.lingque.geo.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UserCreateRequest(
    Long tenantId,
    @NotBlank(message = "用户名不能为空")
    String username,
    String email,
    String phone,
    @NotBlank(message = "密码不能为空")
    String password,
    String realName,
    @NotNull(message = "角色不能为空")
    String role
) {
}
