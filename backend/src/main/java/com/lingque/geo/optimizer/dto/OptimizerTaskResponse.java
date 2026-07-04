package com.lingque.geo.optimizer.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record OptimizerTaskResponse(
    Long id,
    String name,
    String brandName,
    String industry,
    List<String> targetKeywords,
    String status,
    BigDecimal overallScore,
    Integer suggestionCount,
    Integer highPriorityCount,
    Long visibilityRunId,
    String errorMessage,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt,
    List<OptimizerSuggestionResponse> suggestions
) {
}
