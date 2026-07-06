package com.lingque.geo.content.generation.dto;

public record SiteArticlePublishResponse(
        String articleId,
        String publishStatus,
        String publicPath,
        String publicUrl
) {
}
