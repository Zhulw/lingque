package com.lingque.geo.platform.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.platform.dto.PlatformArticleResponse;
import com.lingque.geo.platform.dto.PlatformArticleStatsResponse;
import com.lingque.geo.platform.service.PlatformArticleService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 平台管理员内容管理控制器。
 * 参考主流厂商（阿里云内容安全、微信公众平台内容管理）设计，提供
 * 跨租户的内容查看、筛选、审核、状态管理与统计能力。
 */
@RestController
@RequestMapping("/platform/content")
public class PlatformContentController {

    private final PlatformArticleService platformArticleService;

    public PlatformContentController(PlatformArticleService platformArticleService) {
        this.platformArticleService = platformArticleService;
    }

    /** 获取平台内容概览统计。 */
    @GetMapping("/stats")
    public ApiResponse<PlatformArticleStatsResponse> getStats() {
        return ApiResponse.ok(platformArticleService.getStats());
    }

    /** 跨租户查询文章列表。 */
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

    /** 查询文章总数。 */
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

    /** 获取文章详情。 */
    @GetMapping("/articles/{id}")
    public ApiResponse<PlatformArticleResponse> getArticle(@PathVariable Long id) {
        return ApiResponse.ok(platformArticleService.getArticle(id));
    }

    /** 审核文章（通过 or 驳回）。 */
    @PutMapping("/articles/{id}/review")
    public ApiResponse<Void> reviewArticle(
        @PathVariable Long id,
        @RequestBody Map<String, String> body
    ) {
        platformArticleService.reviewArticle(id, body.get("decision"));
        return ApiResponse.ok(null);
    }

    /** 批量审核文章。 */
    @PutMapping("/articles/batch-review")
    public ApiResponse<Map<String, Object>> batchReview(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Object> rawIds = (List<Object>) body.get("ids");
        List<Long> ids = rawIds.stream()
            .map(id -> Long.valueOf(id.toString()))
            .toList();
        String decision = (String) body.get("decision");
        int count = platformArticleService.batchReview(ids, decision);
        return ApiResponse.ok(Map.of("affected", count));
    }

    /** 更新文章状态（草稿/已发布/已归档）。 */
    @PutMapping("/articles/{id}/status")
    public ApiResponse<Void> updateArticleStatus(
        @PathVariable Long id,
        @RequestBody Map<String, String> body
    ) {
        platformArticleService.updateArticleStatus(id, body.get("status"));
        return ApiResponse.ok(null);
    }

    /** 获取近7天内容趋势。 */
    @GetMapping("/stats/trend")
    public ApiResponse<List<Map<String, Object>>> getTrend() {
        return ApiResponse.ok(platformArticleService.getDailyTrend());
    }

    /** 获取来源分布。 */
    @GetMapping("/stats/source-distribution")
    public ApiResponse<List<Map<String, Object>>> getSourceDistribution() {
        return ApiResponse.ok(platformArticleService.getSourceDistribution());
    }

    /** 导出文章数据为 CSV。 */
    @GetMapping("/articles/export")
    public void exportCsv(
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) Long tenantId,
        @RequestParam(required = false) Long authorId,
        @RequestParam(required = false) String sourceType,
        @RequestParam(required = false) String reviewStatus,
        @RequestParam(required = false) String publishStatus,
        @RequestParam(required = false) String status,
        HttpServletResponse response
    ) throws IOException {
        String csv = platformArticleService.exportCsv(
            keyword, tenantId, authorId, sourceType, reviewStatus, publishStatus, status
        );

        String filename = "content-export-" + LocalDate.now() + ".csv";
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");

        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);
        response.getWriter().write(csv);
    }
}
