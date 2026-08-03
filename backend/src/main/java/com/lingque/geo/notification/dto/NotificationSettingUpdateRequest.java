package com.lingque.geo.notification.dto;

import java.math.BigDecimal;

public record NotificationSettingUpdateRequest(
        Boolean visibilityChange,
        Boolean competitorReplace,
        BigDecimal alertThreshold,
        Boolean emailNotification,
        String webhookUrl,
        String recipientEmail,
        String smtpHost,
        Integer smtpPort,
        String smtpUsername,
        String smtpPassword
) {}
