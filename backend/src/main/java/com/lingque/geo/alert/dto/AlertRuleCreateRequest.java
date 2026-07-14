package com.lingque.geo.alert.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record AlertRuleCreateRequest(
    @NotBlank String name,
    @NotBlank String alertType,
    @NotNull BigDecimal thresholdValue,
    String thresholdOperator,
    Long targetCompetitorId,
    String notifyChannel,
    Integer cooldownMinutes
) {}
