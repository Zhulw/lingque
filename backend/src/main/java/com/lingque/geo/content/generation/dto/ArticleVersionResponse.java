package com.lingque.geo.content.generation.dto;

import java.util.List;

public record ArticleVersionResponse(
        String id,
        String articleId,
        Integer versionNumber,
        String title,
        String summary,
        String content,
        List<String> tags,
        List<String> keywords,
        String status,
        String createdBy,
        String createdAt
) {
}
