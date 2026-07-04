package com.lingque.geo.eeat.dto;

import java.math.BigDecimal;

public record EeatSuggestionResponse(
    Long id,
    String dimension,
    String priority,
    String title,
    String description,
    String action,
    BigDecimal impactScore,
    String status
) {
}
