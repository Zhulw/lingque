package com.lingque.geo.platform.dto;

/**
 * 平台管理员内容管理 - 概览统计。
 */
public record PlatformArticleStatsResponse(
    long totalArticles,
    long publishedArticles,
    long pendingReviewArticles,
    long totalTenants,
    long totalAuthors,
    long todayArticles
) {}
