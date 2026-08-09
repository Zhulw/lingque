package com.lingque.geo.content.generation.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.content.generation.dto.ContentGenerationRequest;
import com.lingque.geo.content.generation.dto.ContentGenerationResponse;
import com.lingque.geo.content.generation.dto.ContentGenerationTaskResponse;
import com.lingque.geo.content.generation.dto.ContentArticleListItem;
import com.lingque.geo.content.generation.dto.ContentArticleDetailResponse;
import com.lingque.geo.content.generation.dto.ContentArticleUpdateRequest;
import com.lingque.geo.content.generation.dto.ArticleUploadResponse;
import com.lingque.geo.content.generation.dto.GeneratedArticleSaveRequest;
import com.lingque.geo.content.generation.dto.GeneratedArticleSaveResponse;
import com.lingque.geo.content.generation.dto.SiteArticlePublishResponse;
import com.lingque.geo.content.generation.dto.ArticlePublishResponse;
import com.lingque.geo.content.generation.dto.ArticleQualityScoreRequest;
import com.lingque.geo.content.generation.dto.ArticleQualityScoreResponse;
import com.lingque.geo.content.generation.dto.ArticleMonitoringTrendResponse;
import com.lingque.geo.content.generation.dto.ArticleApprovalRequest;
import com.lingque.geo.content.generation.dto.ArticleApprovalRecordResponse;
import com.lingque.geo.content.generation.dto.ArticleVersionResponse;
import com.lingque.geo.content.generation.dto.ArticlePublishRecordResponse;
import com.lingque.geo.content.generation.dto.ContentScoreCardResponse;
import com.lingque.geo.content.generation.dto.ArticleOptimizeRequest;
import com.lingque.geo.content.generation.dto.ArticleOptimizeResponse;
import com.lingque.geo.content.generation.dto.BatchPublishRequest;
import com.lingque.geo.content.generation.dto.PublishRecordStatsResponse;
import org.springframework.web.multipart.MultipartFile;
import com.lingque.geo.content.generation.service.ContentGenerationService;
import com.lingque.geo.content.generation.template.ContentTemplateService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/content")
public class ContentGenerationController {

    private final ContentGenerationService contentGenerationService;
    private final ContentTemplateService contentTemplateService;

    public ContentGenerationController(ContentGenerationService contentGenerationService,
                                       ContentTemplateService contentTemplateService) {
        this.contentGenerationService = contentGenerationService;
        this.contentTemplateService = contentTemplateService;
    }

    @PostMapping("/generations")
    public ApiResponse<ContentGenerationResponse> generate(@Valid @RequestBody ContentGenerationRequest request) {
        return new ApiResponse<>(0, "success", contentGenerationService.generate(request));
    }

    @PostMapping("/generations/async")
    public ApiResponse<ContentGenerationTaskResponse> generateAsync(@Valid @RequestBody ContentGenerationRequest request) {
        return new ApiResponse<>(0, "success", contentGenerationService.startAsync(request));
    }

    @GetMapping("/generations/{id}")
    public ApiResponse<ContentGenerationTaskResponse> getGeneration(@PathVariable String id) {
        return new ApiResponse<>(0, "success", contentGenerationService.getGeneration(id));
    }

    @PostMapping("/generations/{id}/cancel")
    public ApiResponse<ContentGenerationTaskResponse> cancelGeneration(@PathVariable String id) {
        return new ApiResponse<>(0, "success", contentGenerationService.cancelGeneration(id));
    }

    @GetMapping("/articles")
    public ApiResponse<List<ContentArticleListItem>> listArticles(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sourceType,
            @RequestParam(required = false) String reviewStatus
    ) {
        return new ApiResponse<>(0, "success", contentGenerationService.listArticles(keyword, sourceType, reviewStatus));
    }

    @GetMapping("/articles/{id}")
    public ApiResponse<ContentArticleDetailResponse> getArticle(@PathVariable String id) {
        return new ApiResponse<>(0, "success", contentGenerationService.getArticle(id));
    }

    @PostMapping("/articles/{id}/quality-score")
    public ApiResponse<ArticleQualityScoreResponse> qualityScore(
            @PathVariable String id,
            @RequestBody ArticleQualityScoreRequest request
    ) {
        return new ApiResponse<>(0, "success", contentGenerationService.qualityScore(id, request));
    }

    @PostMapping("/articles/{id}/score-card")
    public ApiResponse<ContentScoreCardResponse> scoreCard(@PathVariable String id) {
        return new ApiResponse<>(0, "success", contentGenerationService.scoreCard(id));
    }

    @PostMapping("/articles/{id}/optimize")
    public ApiResponse<ArticleOptimizeResponse> optimizeArticle(
            @PathVariable String id,
            @Valid @RequestBody ArticleOptimizeRequest request
    ) {
        return new ApiResponse<>(0, "success", contentGenerationService.optimizeArticle(id, request));
    }

    @GetMapping("/articles/{id}/monitoring-trend")
    public ApiResponse<ArticleMonitoringTrendResponse> monitoringTrend(@PathVariable String id) {
        return new ApiResponse<>(0, "success", contentGenerationService.monitoringTrend(id));
    }

    @PostMapping("/articles/{id}/approvals")
    public ApiResponse<ArticleApprovalRecordResponse> approve(
            @PathVariable String id,
            @RequestBody ArticleApprovalRequest request
    ) {
        return new ApiResponse<>(0, "success", contentGenerationService.approveArticle(id, request));
    }

    @GetMapping("/articles/{id}/approvals")
    public ApiResponse<List<ArticleApprovalRecordResponse>> listApprovals(@PathVariable String id) {
        return new ApiResponse<>(0, "success", contentGenerationService.listArticleApprovals(id));
    }

    @GetMapping("/articles/{id}/versions")
    public ApiResponse<List<ArticleVersionResponse>> listVersions(@PathVariable String id) {
        return new ApiResponse<>(0, "success", contentGenerationService.listArticleVersions(id));
    }

    @PutMapping("/articles/{id}")
    public ApiResponse<ContentArticleDetailResponse> updateArticle(
            @PathVariable String id,
            @RequestBody ContentArticleUpdateRequest request
    ) {
        return new ApiResponse<>(0, "success", contentGenerationService.updateArticle(id, request));
    }

    @GetMapping("/publish-records")
    public ApiResponse<List<ArticlePublishRecordResponse>> listPublishRecords(
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword
    ) {
        return new ApiResponse<>(0, "success", contentGenerationService.listPublishRecords(channel, status, keyword));
    }

    @PostMapping("/articles/{id}/publish-site")
    public ApiResponse<SiteArticlePublishResponse> publishSiteArticle(@PathVariable String id) {
        return new ApiResponse<>(0, "success", contentGenerationService.publishSiteArticle(id));
    }

    @PostMapping("/articles/{id}/publish")
    public ApiResponse<ArticlePublishResponse> publishArticle(@PathVariable String id) {
        return new ApiResponse<>(0, "success", contentGenerationService.publishArticle(id));
    }

    @PostMapping("/articles/from-generation")
    public ApiResponse<GeneratedArticleSaveResponse> saveAsArticle(@Valid @RequestBody GeneratedArticleSaveRequest request) {
        return new ApiResponse<>(0, "success", contentGenerationService.saveAsArticle(request));
    }

    @PostMapping("/articles/upload")
    public ApiResponse<ArticleUploadResponse> uploadArticle(@RequestParam("file") MultipartFile file) {
        return new ApiResponse<>(0, "success", contentGenerationService.uploadArticle(file));
    }

    /** 删除文章（软删除） */
    @DeleteMapping("/articles/{id}")
    public ApiResponse<Void> deleteArticle(@PathVariable String id) {
        contentGenerationService.deleteArticle(id);
        return new ApiResponse<>(0, "success", null);
    }

    /** 批量发布文章到站内 */
    @PostMapping("/articles/batch-publish-site")
    public ApiResponse<List<SiteArticlePublishResponse>> batchPublishSite(@Valid @RequestBody BatchPublishRequest request) {
        return new ApiResponse<>(0, "success", contentGenerationService.batchPublishSite(request.articleIds()));
    }

    /** 发布记录统计 */
    @GetMapping("/publish-records/stats")
    public ApiResponse<PublishRecordStatsResponse> getPublishRecordStats() {
        return new ApiResponse<>(0, "success", contentGenerationService.getPublishRecordStats());
    }

    /** 重试失败发布记录 */
    @PostMapping("/publish-records/{id}/retry")
    public ApiResponse<SiteArticlePublishResponse> retryPublishRecord(@PathVariable String id) {
        return new ApiResponse<>(0, "success", contentGenerationService.retryPublishRecord(id));
    }

    @GetMapping("/templates")
    public ApiResponse<List<com.lingque.geo.content.generation.template.ContentTemplate>> listTemplates() {
        return new ApiResponse<>(0, "success", contentTemplateService.listTemplates());
    }
}
