package com.lingque.geo.optimizer.dto;

import java.math.BigDecimal;

public record OptimizerSuggestionResponse(
    Long id,
    String category,
    String priority,
    String title,
    String description,
    String action,
    BigDecimal impactScore,
    String status
) {
}
