package com.lingque.geo.notification.dto;

import com.lingque.geo.notification.entity.NotificationEntity;
import java.time.OffsetDateTime;

public record NotificationResponse(
    Long id,
    Long userId,
    String type,
    String title,
    String content,
    String level,
    Boolean isRead,
    OffsetDateTime readAt,
    String relatedType,
    Long relatedId,
    String actionUrl,
    OffsetDateTime createdAt
) {
    public static NotificationResponse from(NotificationEntity entity) {
        return new NotificationResponse(
            entity.id,
            entity.userId,
            entity.type,
            entity.title,
            entity.content,
            entity.level,
            entity.isRead,
            entity.readAt,
            entity.relatedType,
            entity.relatedId,
            entity.actionUrl,
            entity.createdAt
        );
    }
}