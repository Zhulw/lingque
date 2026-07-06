package com.lingque.geo.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UserCreateRequest(
    Long tenantId,
    @NotBlank(message = "用户名不能为空")
    String username,
    @Email(message = "邮箱格式不正确")
    String email,
    String phone,
    @NotBlank(message = "密码不能为空")
    String password,
    String realName,
    @NotNull(message = "角色不能为空")
    String role
) {
}
