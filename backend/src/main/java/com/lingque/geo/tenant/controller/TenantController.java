package com.lingque.geo.tenant.controller;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.tenant.dto.TenantCreateRequest;
import com.lingque.geo.tenant.dto.TenantResponse;
import com.lingque.geo.tenant.dto.TenantUpdateRequest;
import com.lingque.geo.tenant.service.TenantService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/tenants")
public class TenantController {

  private final TenantService tenantService;
  private final TenantGuard tenantGuard;

  public TenantController(TenantService tenantService, TenantGuard tenantGuard) {
    this.tenantService = tenantService;
    this.tenantGuard = tenantGuard;
  }

  @GetMapping("/current")
  public ApiResponse<TenantResponse> current() {
    Long tenantId = tenantGuard.requireTenantId();
    return ApiResponse.ok(tenantService.getById(String.valueOf(tenantId)));
  }

  @GetMapping("/{id}")
  public ApiResponse<TenantResponse> getById(@PathVariable String id) {
    if (!tenantGuard.isPlatformAdmin()) {
      Long currentTenantId = tenantGuard.requireTenantId();
      Long requestedTenantId = parseTenantId(id);

      if (!currentTenantId.equals(requestedTenantId)) {
        throw new BizException("无权访问该企业");
      }
    }

    return ApiResponse.ok(tenantService.getById(id));
  }

  @PostMapping
  public ApiResponse<TenantResponse> create(@Valid @RequestBody TenantCreateRequest request) {
    if (!tenantGuard.isPlatformAdmin()) {
      throw new BizException("企业创建仅限平台后台操作");
    }
    return ApiResponse.ok(tenantService.create(request));
  }

  @GetMapping
  public ApiResponse<PageResponse<TenantResponse>> page(
      @RequestParam(defaultValue = "1") long pageNo,
      @RequestParam(defaultValue = "10") long pageSize,
      @RequestParam(required = false) String keyword
  ) {
    if (!tenantGuard.isPlatformAdmin()) {
      throw new BizException("企业列表仅限平台后台查看");
    }
    return ApiResponse.ok(tenantService.page(pageNo, pageSize, keyword));
  }

  @PutMapping("/{id}")
  public ApiResponse<TenantResponse> update(
      @PathVariable String id,
      @Valid @RequestBody TenantUpdateRequest request
  ) {
    if (!tenantGuard.isPlatformAdmin()) {
      throw new BizException("企业修改仅限平台后台操作");
    }
    return ApiResponse.ok(tenantService.update(id, request));
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@PathVariable String id) {
    if (!tenantGuard.isPlatformAdmin()) {
      throw new BizException("企业删除仅限平台后台操作");
    }
    tenantService.delete(id);
    return ApiResponse.ok();
  }

  private Long parseTenantId(String id) {
    try {
      return Long.valueOf(id);
    } catch (NumberFormatException ex) {
      throw new BizException("企业ID格式不正确");
    }
  }
}
