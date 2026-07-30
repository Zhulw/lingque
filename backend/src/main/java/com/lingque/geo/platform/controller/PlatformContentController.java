package com.lingque.geo.platform.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.platform.dto.PlatformArticleResponse;
import com.lingque.geo.platform.dto.PlatformArticleStatsResponse;
import com.lingque.geo.platform.service.PlatformArticleService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 平台管理员内容管理控制器。
 * 参考主流厂商（阿里云内容安全、微信公众平台内容管理）设计，提供
 * 跨租户的内容查看、筛选与统计能力，帮助超级管理员统一管控各租户的内容质量。
 */
@RestController
@RequestMapping("/platform/content")
public class PlatformContentController {

    private final PlatformArticleService platformArticleService;

    public PlatformContentController(PlatformArticleService platformArticleService) {
        this.platformArticleService = platformArticleService;
    }

    /**
     * 获取平台内容概览统计。
     */
    @GetMapping("/stats")
    public ApiResponse<PlatformArticleStatsResponse> getStats() {
        return ApiResponse.ok(platformArticleService.getStats());
    }

    /**
     * 跨租户查询文章列表。
     */
    @GetMapping("/articles")
    public ApiResponse<List<PlatformArticleResponse>> listArticles(
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) Long tenantId,
        @RequestParam(required = false) Long authorId,
        @RequestParam(required = false) String sourceType,
        @RequestParam(required = false) String reviewStatus,
        @RequestParam(required = false) String publishStatus,
        @RequestParam(required = false) String status,
        @RequestParam(defaultValue = "0") int offset,
        @RequestParam(defaultValue = "20") int limit
    ) {
        return ApiResponse.ok(platformArticleService.listArticles(
            keyword, tenantId, authorId, sourceType, reviewStatus, publishStatus, status, offset, limit
        ));
    }

    /**
     * 查询文章总数。
     */
    @GetMapping("/articles/count")
    public ApiResponse<Long> countArticles(
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) Long tenantId,
        @RequestParam(required = false) Long authorId,
        @RequestParam(required = false) String sourceType,
        @RequestParam(required = false) String reviewStatus,
        @RequestParam(required = false) String publishStatus,
        @RequestParam(required = false) String status
    ) {
        return ApiResponse.ok(platformArticleService.countArticles(
            keyword, tenantId, authorId, sourceType, reviewStatus, publishStatus, status
        ));
    }

    /**
     * 获取文章详情。
     */
    @GetMapping("/articles/{id}")
    public ApiResponse<PlatformArticleResponse> getArticle(@PathVariable Long id) {
        return ApiResponse.ok(platformArticleService.getArticle(id));
    }
}
