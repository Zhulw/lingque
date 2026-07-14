package com.lingque.geo.knowledge.dto;

public record KnowledgeCitationArticleResponse(
        String id,
        String tenantId,
        String title,
        String status,
        String sourceType,
        String createdAt,
        String updatedAt
) {
}
