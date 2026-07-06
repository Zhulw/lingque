package com.lingque.geo.publishing;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.publishing.dto.*;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/publishing")
public class PublishingController {

  private final PublishingService publishingService;

  public PublishingController(PublishingService publishingService) {
    this.publishingService = publishingService;
  }

  @PostMapping("/tasks")
  public ApiResponse<PublishingTaskResponse> create(@Valid @RequestBody PublishingTaskCreateRequest request) {
    return ApiResponse.ok(publishingService.create(request));
  }

  @PostMapping("/tasks/compat")
  public Map<String, Object> createTask(@RequestBody Map<String, Object> request) {
    return publishingService.createTask(request);
  }

  @GetMapping("/tasks/{id}")
  public ApiResponse<PublishingTaskResponse> getById(@PathVariable String id) {
    return ApiResponse.ok(publishingService.getById(id));
  }

  @GetMapping("/tasks")
  public ApiResponse<PageResponse<PublishingTaskResponse>> page(
      @RequestParam(defaultValue = "1") long pageNo,
      @RequestParam(defaultValue = "10") long pageSize,
      @RequestParam(required = false) Long articleId,
      @RequestParam(required = false) Long mediaOutletId,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String keyword
  ) {
    return ApiResponse.ok(publishingService.page(pageNo, pageSize, articleId, mediaOutletId, status, keyword));
  }

  @PutMapping("/tasks/{id}")
  public ApiResponse<PublishingTaskResponse> update(
      @PathVariable String id,
      @Valid @RequestBody PublishingTaskUpdateRequest request
  ) {
    return ApiResponse.ok(publishingService.update(id, request));
  }

  @DeleteMapping("/tasks/{id}")
  public ApiResponse<Void> delete(@PathVariable String id) {
    publishingService.delete(id);
    return ApiResponse.ok();
  }
}
