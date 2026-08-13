package com.lingque.geo.optimizer.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.optimizer.dto.OptimizerSuggestionResponse;
import com.lingque.geo.optimizer.dto.OptimizerTaskCreateRequest;
import com.lingque.geo.optimizer.dto.OptimizerTaskResponse;
import com.lingque.geo.optimizer.service.OptimizerService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/optimizer")
public class OptimizerController {

  private final OptimizerService optimizerService;

  public OptimizerController(OptimizerService optimizerService) {
    this.optimizerService = optimizerService;
  }

  @PostMapping("/tasks")
  public ApiResponse<OptimizerTaskResponse> createAndRun(
      @Valid @RequestBody OptimizerTaskCreateRequest request) {
    return ApiResponse.ok(optimizerService.createAndRun(request));
  }

  @GetMapping("/tasks")
  public ApiResponse<PageResponse<OptimizerTaskResponse>> pageTasks(
      @RequestParam(defaultValue = "1") int pageNo,
      @RequestParam(defaultValue = "10") int pageSize) {
    return ApiResponse.ok(optimizerService.pageTasks(pageNo, pageSize));
  }

  @GetMapping("/tasks/{id}")
  public ApiResponse<OptimizerTaskResponse> getTask(@PathVariable Long id) {
    return ApiResponse.ok(optimizerService.getTask(id));
  }

  @GetMapping("/tasks/{taskId}/suggestions")
  public ApiResponse<List<OptimizerSuggestionResponse>> getSuggestions(
      @PathVariable Long taskId) {
    return ApiResponse.ok(optimizerService.getSuggestions(taskId));
  }

  @PutMapping("/suggestions/{id}/status")
  public ApiResponse<Void> updateSuggestionStatus(
      @PathVariable Long id,
      @RequestBody Map<String, String> body) {
    optimizerService.updateSuggestionStatus(id, body.get("status"));
    return ApiResponse.ok();
  }

  /** 优化建议一键转为协作任务 */
  @PostMapping("/suggestions/{id}/to-task")
  public ApiResponse<Map<String, Long>> convertSuggestionToTask(
      @PathVariable Long id,
      @RequestBody(required = false) Map<String, String> body) {
    Map<String, String> payload = body == null ? Map.of() : body;
    Long assigneeId = null;
    if (payload.get("assigneeId") != null && !payload.get("assigneeId").isBlank()) {
      assigneeId = Long.valueOf(payload.get("assigneeId"));
    }
    Long taskId = optimizerService.convertSuggestionToTask(id, assigneeId, payload.get("dueAt"));
    return ApiResponse.ok(Map.of("taskId", taskId));
  }

  @DeleteMapping("/tasks/{id}")
  public ApiResponse<Void> deleteTask(@PathVariable Long id) {
    optimizerService.deleteTask(id);
    return ApiResponse.ok();
  }
}
