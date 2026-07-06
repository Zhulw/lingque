package com.lingque.geo.log.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.log.dto.OperationLogResponse;
import com.lingque.geo.log.service.OperationLogService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/operation-logs")
public class OperationLogController {

  private final OperationLogService operationLogService;

  public OperationLogController(OperationLogService operationLogService) {
    this.operationLogService = operationLogService;
  }

  @GetMapping("/{id}")
  public ApiResponse<OperationLogResponse> getById(@PathVariable String id) {
    return ApiResponse.ok(operationLogService.getById(id));
  }

  @GetMapping
  public ApiResponse<PageResponse<OperationLogResponse>> page(
      @RequestParam(defaultValue = "1") long pageNo,
      @RequestParam(defaultValue = "10") long pageSize,
      @RequestParam(required = false) String module,
      @RequestParam(required = false) String operation,
      @RequestParam(required = false) Long userId
  ) {
    return ApiResponse.ok(operationLogService.page(pageNo, pageSize, module, operation, userId));
  }
}
