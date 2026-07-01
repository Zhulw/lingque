package com.lingque.geo.content.generation.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.content.generation.dto.ContentGenerationRequest;
import com.lingque.geo.content.generation.dto.ContentGenerationResponse;
import com.lingque.geo.content.generation.dto.ContentGenerationTaskResponse;
import com.lingque.geo.content.generation.dto.ContentArticleListItem;
import com.lingque.geo.content.generation.dto.ContentArticleDetailResponse;
import com.lingque.geo.content.generation.dto.ContentArticleUpdateRequest;
import com.lingque.geo.content.generation.dto.GeneratedArticleSaveRequest;
import com.lingque.geo.content.generation.dto.GeneratedArticleSaveResponse;
import com.lingque.geo.content.generation.dto.SiteArticlePublishResponse;
import com.lingque.geo.content.generation.dto.ArticlePublishRecordResponse;
import com.lingque.geo.content.generation.service.ContentGenerationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/content")
public class ContentGenerationController {

    private final ContentGenerationService contentGenerationService;

    public ContentGenerationController(ContentGenerationService contentGenerationService) {
        this.contentGenerationService = contentGenerationService;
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

    @PostMapping("/articles/from-generation")
    public ApiResponse<GeneratedArticleSaveResponse> saveAsArticle(@Valid @RequestBody GeneratedArticleSaveRequest request) {
        return new ApiResponse<>(0, "success", contentGenerationService.saveAsArticle(request));
    }
}
