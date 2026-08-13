package com.lingque.geo.brand.controller;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.brand.dto.*;
import com.lingque.geo.brand.service.BrandProfileService;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/brands")
public class BrandProfileController {

  private final BrandProfileService brandProfileService;
  private final TenantGuard tenantGuard;

  public BrandProfileController(BrandProfileService brandProfileService, TenantGuard tenantGuard) {
    this.brandProfileService = brandProfileService;
    this.tenantGuard = tenantGuard;
  }

  @PostMapping
  public ApiResponse<BrandProfileResponse> create(@Valid @RequestBody BrandProfileCreateRequest request) {
    return ApiResponse.ok(brandProfileService.create(request));
  }

  @GetMapping("/current")
  public ApiResponse<BrandProfileResponse> getCurrentTenantBrand() {
    Long tenantId = tenantGuard.requireTenantId();
    return ApiResponse.ok(brandProfileService.getCurrentTenantBrand(tenantId));
  }

  @GetMapping("/{id}")
  public ApiResponse<BrandProfileResponse> getById(@PathVariable String id) {
    return ApiResponse.ok(brandProfileService.getById(id));
  }

  @GetMapping
  public ApiResponse<PageResponse<BrandProfileResponse>> page(
      @RequestParam(defaultValue = "1") long pageNo,
      @RequestParam(defaultValue = "10") long pageSize,
      @RequestParam(required = false) String keyword
  ) {
    return ApiResponse.ok(brandProfileService.page(pageNo, pageSize, keyword));
  }

  @PutMapping("/{id}")
  public ApiResponse<BrandProfileResponse> update(
      @PathVariable String id,
      @Valid @RequestBody BrandProfileUpdateRequest request
  ) {
    return ApiResponse.ok(brandProfileService.update(id, request));
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@PathVariable String id) {
    brandProfileService.delete(id);
    return ApiResponse.ok();
  }
}
