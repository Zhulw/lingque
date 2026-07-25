package com.lingque.geo.notification.dto;

import jakarta.validation.constraints.NotBlank;

public record MailTestRequest(
    @NotBlank(message = "收件邮箱不能为空")
    String email
) {}
