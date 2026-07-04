package com.lingque.geo.eeat.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record EeatAssessmentResponse(
    Long id,
    String name,
    String brandName,
    String websiteUrl,
    String industry,
    String contentSummary,
    String status,
    BigDecimal overallScore,
    BigDecimal experienceScore,
    BigDecimal expertiseScore,
    BigDecimal authorityScore,
    BigDecimal trustScore,
    String dimensionDetails,
    Integer suggestionCount,
    Integer highPriorityCount,
    String errorMessage,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt,
    List<EeatSuggestionResponse> suggestions
) {
}
