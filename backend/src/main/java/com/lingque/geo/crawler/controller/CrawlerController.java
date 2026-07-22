package com.lingque.geo.crawler.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.crawler.dto.CrawlReportDtos.CrawlerReportSummary;
import com.lingque.geo.crawler.dto.CrawlerResultResponse;
import com.lingque.geo.crawler.dto.CrawlerTaskCreateRequest;
import com.lingque.geo.crawler.dto.CrawlerTaskResponse;
import com.lingque.geo.crawler.service.CrawlReportAnalysisService;
import com.lingque.geo.crawler.service.CrawlerService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/crawler")
public class CrawlerController {

  private final CrawlerService crawlerService;
  private final CrawlReportAnalysisService reportAnalysisService;

  public CrawlerController(CrawlerService crawlerService,
      CrawlReportAnalysisService reportAnalysisService) {
    this.crawlerService = crawlerService;
    this.reportAnalysisService = reportAnalysisService;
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

  /** 生成检测报告 */
  @GetMapping("/tasks/{taskId}/report")
  public ApiResponse<CrawlerReportSummary> generateReport(@PathVariable Long taskId) {
    return ApiResponse.ok(reportAnalysisService.generateReport(taskId));
  }

  @DeleteMapping("/tasks/{id}")
  public ApiResponse<Void> deleteTask(@PathVariable Long id) {
    crawlerService.deleteTask(id);
    return ApiResponse.ok();
  }
}
