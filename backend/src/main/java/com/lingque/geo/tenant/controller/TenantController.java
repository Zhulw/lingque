package com.lingque.geo.tenant.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.tenant.dto.TenantCreateRequest;
import com.lingque.geo.tenant.dto.TenantResponse;
import com.lingque.geo.tenant.dto.TenantUpdateRequest;
import com.lingque.geo.tenant.service.TenantService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tenants")
public class TenantController {

  private final TenantService tenantService;

  public TenantController(TenantService tenantService) {
    this.tenantService = tenantService;
  }

  @PostMapping
  public ApiResponse<TenantResponse> create(@Valid @RequestBody TenantCreateRequest request) {
    return ApiResponse.ok(tenantService.create(request));
  }

  @GetMapping("/{id}")
  public ApiResponse<TenantResponse> getById(@PathVariable String id) {
    return ApiResponse.ok(tenantService.getById(id));
  }

  @GetMapping
  public ApiResponse<PageResponse<TenantResponse>> page(
      @RequestParam(defaultValue = "1") long pageNo,
      @RequestParam(defaultValue = "10") long pageSize,
      @RequestParam(required = false) String keyword
  ) {
    return ApiResponse.ok(tenantService.page(pageNo, pageSize, keyword));
  }

  @PutMapping("/{id}")
  public ApiResponse<TenantResponse> update(
      @PathVariable String id,
      @Valid @RequestBody TenantUpdateRequest request
  ) {
    return ApiResponse.ok(tenantService.update(id, request));
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@PathVariable String id) {
    tenantService.delete(id);
    return ApiResponse.ok();
  }
}
