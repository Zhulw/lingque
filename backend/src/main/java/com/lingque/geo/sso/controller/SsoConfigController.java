package com.lingque.geo.sso.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.log.annotation.OperationLog;
import com.lingque.geo.sso.dto.SsoConfigRequest;
import com.lingque.geo.sso.dto.SsoConfigResponse;
import com.lingque.geo.sso.service.SsoConfigService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/sso-configs")
public class SsoConfigController {

  private final SsoConfigService ssoConfigService;

  public SsoConfigController(SsoConfigService ssoConfigService) {
    this.ssoConfigService = ssoConfigService;
  }

  @GetMapping
  public ApiResponse<List<SsoConfigResponse>> list() {
    return ApiResponse.ok(ssoConfigService.listConfigs());
  }

  @PostMapping
  @OperationLog(module = "SSO", operation = "create", description = "创建单点登录配置")
  public ApiResponse<SsoConfigResponse> create(@RequestBody SsoConfigRequest request) {
    return ApiResponse.ok(ssoConfigService.create(request));
  }

  @PutMapping("/{id}")
  @OperationLog(module = "SSO", operation = "update", description = "更新单点登录配置")
  public ApiResponse<SsoConfigResponse> update(@PathVariable Long id, @RequestBody SsoConfigRequest request) {
    return ApiResponse.ok(ssoConfigService.update(id, request));
  }

  @DeleteMapping("/{id}")
  @OperationLog(module = "SSO", operation = "delete", description = "删除单点登录配置")
  public ApiResponse<Void> delete(@PathVariable Long id) {
    ssoConfigService.delete(id);
    return ApiResponse.ok();
  }
}
