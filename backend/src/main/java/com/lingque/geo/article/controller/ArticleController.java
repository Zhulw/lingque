package com.lingque.geo.article.controller;

import com.lingque.geo.article.dto.*;
import com.lingque.geo.article.service.ArticleService;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/articles")
public class ArticleController {

  private final ArticleService articleService;

  public ArticleController(ArticleService articleService) {
    this.articleService = articleService;
  }

  @PostMapping
  public ApiResponse<ArticleResponse> create(@Valid @RequestBody ArticleCreateRequest request) {
    return ApiResponse.ok(articleService.create(request));
  }

  @GetMapping("/{id}")
  public ApiResponse<ArticleResponse> getById(@PathVariable String id) {
    return ApiResponse.ok(articleService.getById(id));
  }

  @GetMapping
  public ApiResponse<PageResponse<ArticleResponse>> page(
      @RequestParam(defaultValue = "1") long pageNo,
      @RequestParam(defaultValue = "10") long pageSize,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String keyword
  ) {
    return ApiResponse.ok(articleService.page(pageNo, pageSize, status, keyword));
  }

  @PutMapping("/{id}")
  public ApiResponse<ArticleResponse> update(
      @PathVariable String id,
      @Valid @RequestBody ArticleUpdateRequest request
  ) {
    return ApiResponse.ok(articleService.update(id, request));
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@PathVariable String id) {
    articleService.delete(id);
    return ApiResponse.ok();
  }
}
