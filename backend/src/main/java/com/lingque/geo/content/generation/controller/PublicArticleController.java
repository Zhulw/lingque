package com.lingque.geo.content.generation.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.content.generation.dto.PublicArticleResponse;
import com.lingque.geo.content.generation.service.ContentGenerationService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/public/articles")
public class PublicArticleController {

    private final ContentGenerationService contentGenerationService;

    public PublicArticleController(ContentGenerationService contentGenerationService) {
        this.contentGenerationService = contentGenerationService;
    }

    @GetMapping("/{id}")
    public ApiResponse<PublicArticleResponse> getPublicArticle(@PathVariable String id) {
        return new ApiResponse<>(0, "success", contentGenerationService.getPublicArticle(id));
    }
}
