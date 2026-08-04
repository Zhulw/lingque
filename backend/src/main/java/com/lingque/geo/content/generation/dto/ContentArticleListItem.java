package com.lingque.geo.content.generation.dto;

import java.math.BigDecimal;
import java.util.List;

public record ContentArticleListItem(
        String id,
        String title,
        String status,
        String sourceType,
        String generationRecordId,
        String reviewStatus,
        String publishStatus,
        String visibilityRecheckStatus,
        BigDecimal qualityScore,
        String createdAt,
        List<String> tags,
        List<String> keywords,
        String schemaJsonLd,
        String assigneeId,
        String assigneeName,
        String dueDate
) {
}
