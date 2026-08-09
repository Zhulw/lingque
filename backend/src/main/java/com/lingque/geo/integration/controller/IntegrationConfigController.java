package com.lingque.geo.integration.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.integration.dto.IntegrationConfigRequest;
import com.lingque.geo.integration.dto.IntegrationConfigResponse;
import com.lingque.geo.integration.service.IntegrationConfigService;
import com.lingque.geo.log.annotation.OperationLog;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/integrations")
public class IntegrationConfigController {

  private final IntegrationConfigService integrationConfigService;

  public IntegrationConfigController(IntegrationConfigService integrationConfigService) {
    this.integrationConfigService = integrationConfigService;
  }

  @GetMapping
  public ApiResponse<List<IntegrationConfigResponse>> list() {
    return ApiResponse.ok(integrationConfigService.listConfigs());
  }

  @PostMapping
  @OperationLog(module = "INTEGRATION", operation = "create", description = "创建集成配置")
  public ApiResponse<IntegrationConfigResponse> create(@RequestBody IntegrationConfigRequest request) {
    return ApiResponse.ok(integrationConfigService.create(request));
  }

  @PutMapping("/{id}")
  @OperationLog(module = "INTEGRATION", operation = "update", description = "更新集成配置")
  public ApiResponse<IntegrationConfigResponse> update(@PathVariable Long id, @RequestBody IntegrationConfigRequest request) {
    return ApiResponse.ok(integrationConfigService.update(id, request));
  }

  @DeleteMapping("/{id}")
  @OperationLog(module = "INTEGRATION", operation = "delete", description = "删除集成配置")
  public ApiResponse<Void> delete(@PathVariable Long id) {
    integrationConfigService.delete(id);
    return ApiResponse.ok();
  }

  @PostMapping("/{id}/test")
  @OperationLog(module = "INTEGRATION", operation = "test", description = "测试集成连通性")
  public ApiResponse<IntegrationConfigResponse> test(@PathVariable Long id) {
    return ApiResponse.ok(integrationConfigService.test(id));
  }
}
