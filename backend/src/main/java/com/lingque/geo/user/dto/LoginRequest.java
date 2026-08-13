package com.lingque.geo.user.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
    @NotBlank(message = "用户名不能为空")
    String username,
    @NotBlank(message = "密码不能为空")
    String password,
    // 仅在验证码启用时必填，由 AuthController 依据配置校验
    String captchaVerifyParam
) {
}
