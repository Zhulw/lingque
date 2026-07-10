package com.lingque.geo.article.dto;

import com.lingque.geo.article.entity.ArticleEntity;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;

public record ArticleResponse(
    Long id,
    Long tenantId,
    String title,
    String content,
    String summary,
    String coverImage,
    Long authorId,
    String status,
    List<String> tags,
    List<String> keywords,
    String schemaJsonLd,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
  public static ArticleResponse from(ArticleEntity entity) {
    List<String> tagsList = entity.tags != null ? Arrays.asList(entity.tags.split(",")) : List.of();
    List<String> keywordsList = entity.keywords != null ? Arrays.asList(entity.keywords.split(",")) : List.of();

    return new ArticleResponse(
        entity.id,
        entity.tenantId,
        entity.title,
        entity.content,
        entity.summary,
        entity.coverImage,
        entity.authorId,
        entity.status,
        tagsList,
        keywordsList,
        entity.schemaJsonLd,
        entity.createdAt,
        entity.updatedAt
    );
  }
}
