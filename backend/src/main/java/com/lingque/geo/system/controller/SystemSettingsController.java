package com.lingque.geo.system.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.system.dto.SystemSettingsResponse;
import com.lingque.geo.system.dto.SystemSettingsUpdateRequest;
import com.lingque.geo.system.service.SystemSettingsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/system-settings")
@PreAuthorize("hasRole('TENANT_ADMIN')")
public class SystemSettingsController {

  private final SystemSettingsService systemSettingsService;

  public SystemSettingsController(SystemSettingsService systemSettingsService) {
    this.systemSettingsService = systemSettingsService;
  }

  @GetMapping("/advanced")
  public ApiResponse<SystemSettingsResponse> getAdvanced() {
    return ApiResponse.ok(systemSettingsService.get());
  }

  @PutMapping("/advanced")
  public ApiResponse<SystemSettingsResponse> updateAdvanced(@Valid @RequestBody SystemSettingsUpdateRequest request) {
    return ApiResponse.ok(systemSettingsService.update(request));
  }
}
