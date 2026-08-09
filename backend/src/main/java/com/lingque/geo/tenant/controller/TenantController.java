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

  /**
   * 当前企业的管理员编辑自己企业资料（含扩展字段：Logo/官网/规模/简介/地区/时区/品牌色）。
   * 不允许通过此接口修改 status，status 由平台管理员维护。
   */
  @PutMapping("/current")
  public ApiResponse<TenantResponse> updateCurrent(@Valid @RequestBody TenantUpdateRequest request) {
    tenantGuard.requireTenantAdmin();
    Long tenantId = tenantGuard.requireTenantId();
    TenantUpdateRequest sanitized = new TenantUpdateRequest(
        request.name(),
        request.shortName(),
        request.industry(),
        request.contactName(),
        request.contactPhone(),
        request.contactEmail(),
        null,
        request.remark(),
        request.logoUrl(),
        request.website(),
        request.scale(),
        request.description(),
        request.region(),
        request.timezone(),
        request.brandColor()
    );
    return ApiResponse.ok(tenantService.update(String.valueOf(tenantId), sanitized));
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
