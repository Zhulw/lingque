package com.lingque.geo.notification.dto;

public record NotificationResponse(
    String id,
    String type,
    String title,
    String content,
    String link,
    String data,
    Boolean isRead,
    String createdAt
) {
}