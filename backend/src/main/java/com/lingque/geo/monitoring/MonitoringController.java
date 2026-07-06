package com.lingque.geo.monitoring;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.monitoring.dto.MonitoringRecordResponse;
import com.lingque.geo.monitoring.entity.MonitoringRecordEntity;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/monitoring")
public class MonitoringController {

  private final MonitoringService monitoringService;

  public MonitoringController(MonitoringService monitoringService) {
    this.monitoringService = monitoringService;
  }

  @GetMapping("/summary")
  public ApiResponse<Map<String, Object>> summary() {
    return ApiResponse.ok(monitoringService.summary());
  }

  @GetMapping("/records/{id}")
  public ApiResponse<MonitoringRecordResponse> getById(@PathVariable String id) {
    return ApiResponse.ok(monitoringService.getById(id));
  }

  @GetMapping("/records")
  public ApiResponse<PageResponse<MonitoringRecordResponse>> page(
      @RequestParam(defaultValue = "1") long pageNo,
      @RequestParam(defaultValue = "10") long pageSize,
      @RequestParam(required = false) String platform
  ) {
    return ApiResponse.ok(monitoringService.page(pageNo, pageSize, platform));
  }

  @PostMapping("/records")
  public ApiResponse<MonitoringRecordResponse> create(@Valid @RequestBody MonitoringRecordEntity request) {
    return ApiResponse.ok(monitoringService.create(request));
  }
}
