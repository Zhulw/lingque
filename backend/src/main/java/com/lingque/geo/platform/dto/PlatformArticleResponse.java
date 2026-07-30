package com.lingque.geo.platform.dto;

import java.time.OffsetDateTime;

/**
 * 平台管理员内容管理 - 文章响应。
 * 参考主流厂商（阿里云、微信公众平台）超级管理员的内容管控能力设计，
 * 提供跨租户的文章审核与管理视图。
 */
public record PlatformArticleResponse(
    Long id,
    Long tenantId,
    String tenantName,
    Long authorId,
    String authorName,
    String title,
    String content,
    String summary,
    String contentType,
    String sourceType,
    String status,
    String reviewStatus,
    String publishStatus,
    Double qualityScore,
    String tags,
    String keywords,
    int publishedPlatformCount,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {}
