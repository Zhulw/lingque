package com.lingque.geo.content.generation.dto;

public record ArticlePublishRecordResponse(
        String id,
        String articleId,
        String articleTitle,
        String channel,
        String channelName,
        String publishStatus,
        String publicPath,
        String publicUrl,
        String errorMessage,
        String publishedAt,
        String createdAt
) {
}
