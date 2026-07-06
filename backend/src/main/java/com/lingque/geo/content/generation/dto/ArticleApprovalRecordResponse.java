package com.lingque.geo.content.generation.dto;

public record ArticleApprovalRecordResponse(
        String id,
        String articleId,
        String approverName,
        String action,
        String comment,
        String createdAt
) {
}
