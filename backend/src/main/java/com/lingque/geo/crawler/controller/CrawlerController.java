package com.lingque.geo.crawler.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.crawler.dto.CrawlerResultResponse;
import com.lingque.geo.crawler.dto.CrawlerTaskCreateRequest;
import com.lingque.geo.crawler.dto.CrawlerTaskResponse;
import com.lingque.geo.crawler.service.CrawlerService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/crawler")
public class CrawlerController {

  private final CrawlerService crawlerService;

  public CrawlerController(CrawlerService crawlerService) {
    this.crawlerService = crawlerService;
  }

  @PostMapping("/tasks")
  public ApiResponse<CrawlerTaskResponse> createAndRun(
      @Valid @RequestBody CrawlerTaskCreateRequest request) {
    return ApiResponse.ok(crawlerService.createAndRun(request));
  }

  @GetMapping("/tasks")
  public ApiResponse<PageResponse<CrawlerTaskResponse>> pageTasks(
      @RequestParam(defaultValue = "1") int pageNo,
      @RequestParam(defaultValue = "10") int pageSize) {
    return ApiResponse.ok(crawlerService.pageTasks(pageNo, pageSize));
  }

  @GetMapping("/tasks/{id}")
  public ApiResponse<CrawlerTaskResponse> getTask(@PathVariable Long id) {
    return ApiResponse.ok(crawlerService.getTask(id));
  }

  @GetMapping("/tasks/{taskId}/results")
  public ApiResponse<List<CrawlerResultResponse>> getResults(@PathVariable Long taskId) {
    return ApiResponse.ok(crawlerService.getResults(taskId));
  }

  @GetMapping("/tasks/{taskId}/export")
  public ApiResponse<List<CrawlerResultResponse>> exportResults(@PathVariable Long taskId) {
    return ApiResponse.ok(crawlerService.exportResults(taskId));
  }
}
