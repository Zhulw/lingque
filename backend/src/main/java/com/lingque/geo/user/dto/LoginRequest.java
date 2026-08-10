package com.lingque.geo.user.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
    @NotBlank(message = "用户名不能为空")
    String username,
    @NotBlank(message = "密码不能为空")
    String password,
    @NotBlank(message = "请先完成安全验证")
    String captchaVerifyParam
) {
}
