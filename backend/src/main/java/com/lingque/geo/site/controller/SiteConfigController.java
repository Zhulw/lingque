package com.lingque.geo.site.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.site.dto.SiteConfigCreateRequest;
import com.lingque.geo.site.dto.SiteConfigResponse;
import com.lingque.geo.site.dto.SiteConfigUpdateRequest;
import com.lingque.geo.site.service.SiteConfigService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/site-configs")
public class SiteConfigController {

  private final SiteConfigService siteConfigService;

  public SiteConfigController(SiteConfigService siteConfigService) {
    this.siteConfigService = siteConfigService;
  }

  @PostMapping
  public ApiResponse<SiteConfigResponse> create(@Valid @RequestBody SiteConfigCreateRequest request) {
    return ApiResponse.ok(siteConfigService.create(request));
  }

  @GetMapping("/{id}")
  public ApiResponse<SiteConfigResponse> getById(@PathVariable String id) {
    return ApiResponse.ok(siteConfigService.getById(id));
  }

  @GetMapping("/current")
  public ApiResponse<SiteConfigResponse> getCurrent() {
    return ApiResponse.ok(siteConfigService.getCurrent());
  }

  @GetMapping
  public ApiResponse<PageResponse<SiteConfigResponse>> page(
      @RequestParam(defaultValue = "1") long pageNo,
      @RequestParam(defaultValue = "10") long pageSize,
      @RequestParam(required = false) Boolean isActive
  ) {
    return ApiResponse.ok(siteConfigService.page(pageNo, pageSize, isActive));
  }

  @PutMapping("/{id}")
  public ApiResponse<SiteConfigResponse> update(
      @PathVariable String id,
      @Valid @RequestBody SiteConfigUpdateRequest request
  ) {
    return ApiResponse.ok(siteConfigService.update(id, request));
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@PathVariable String id) {
    siteConfigService.delete(id);
    return ApiResponse.ok();
  }
}
