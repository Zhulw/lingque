package com.lingque.geo.content.generation.dto;

import java.math.BigDecimal;
import java.util.List;

public record PublicArticleResponse(
        String id,
        String title,
        String summary,
        String content,
        String contentType,
        String sourceType,
        BigDecimal qualityScore,
        String createdAt,
        String updatedAt,
        List<String> tags,
        List<String> keywords
) {
}
