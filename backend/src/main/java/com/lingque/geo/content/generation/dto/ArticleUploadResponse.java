package com.lingque.geo.content.generation.dto;

public record ArticleUploadResponse(
        String articleId,
        String title,
        String sourceType,
        String status
) {
}
