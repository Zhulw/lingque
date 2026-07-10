package com.lingque.geo.article.dto;

import java.util.List;

public record ArticleUpdateRequest(
    String title,
    String content,
    String summary,
    String coverImage,
    String status,
    List<String> tags,
    List<String> keywords,
    String schemaJsonLd
) {
}
