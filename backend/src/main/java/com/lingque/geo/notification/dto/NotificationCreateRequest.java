package com.lingque.geo.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record NotificationCreateRequest(
    @NotNull(message = "用户ID不能为空")
    Long userId,
    @NotBlank(message = "通知类型不能为空")
    String type,
    @NotBlank(message = "通知标题不能为空")
    String title,
    @NotBlank(message = "通知内容不能为空")
    String content,
    String level,
    String relatedType,
    Long relatedId,
    String actionUrl
) {
    public NotificationCreateRequest {
        if (level == null) {
            level = "INFO";
        }
    }
}