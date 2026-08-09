package com.lingque.geo.notification.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record NotificationSettingUpdateRequest(
        Boolean visibilityChange,
        Boolean competitorReplace,
        @DecimalMin("0") @DecimalMax("100") BigDecimal alertThreshold,
        Boolean emailNotification,
        @Size(max = 2000) String webhookUrl,
        @Size(max = 2000) String recipientEmail,
        @Size(max = 255) String smtpHost,
        @Min(1) @Max(65535) Integer smtpPort,
        @Size(max = 255) String smtpUsername,
        @Size(max = 1000) String smtpPassword,
        Boolean weeklyDigestEnabled
) {}
