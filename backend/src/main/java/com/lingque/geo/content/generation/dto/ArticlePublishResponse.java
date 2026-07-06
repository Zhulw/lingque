package com.lingque.geo.content.generation.dto;

public record ArticlePublishResponse(
        String articleId,
        String publishStatus,
        Long publishingTaskId,
        String status
) {
}
