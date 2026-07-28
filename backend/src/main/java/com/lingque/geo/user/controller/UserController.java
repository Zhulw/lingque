package com.lingque.geo.user.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.user.dto.UserCreateRequest;
import com.lingque.geo.user.dto.UserResponse;
import com.lingque.geo.user.dto.UserStatsResponse;
import com.lingque.geo.user.dto.UserUpdateRequest;
import com.lingque.geo.user.service.SysUserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
public class UserController {

  private final SysUserService userService;

  public UserController(SysUserService userService) {
    this.userService = userService;
  }

  @PostMapping
  @PreAuthorize("hasAnyRole('TENANT_ADMIN', 'PLATFORM_ADMIN')")
  public ApiResponse<UserResponse> create(@Valid @RequestBody UserCreateRequest request) {
    return ApiResponse.ok(userService.create(request));
  }

  @GetMapping("/{id}")
  @PreAuthorize("hasAnyRole('TENANT_ADMIN', 'PLATFORM_ADMIN')")
  public ApiResponse<UserResponse> getById(@PathVariable String id) {
    return ApiResponse.ok(userService.getById(id));
  }

  @GetMapping
  @PreAuthorize("hasAnyRole('TENANT_ADMIN', 'PLATFORM_ADMIN')")
  public ApiResponse<PageResponse<UserResponse>> page(
      @RequestParam(defaultValue = "1") long pageNo,
      @RequestParam(defaultValue = "10") long pageSize,
      @RequestParam(required = false) String keyword
  ) {
    return ApiResponse.ok(userService.page(pageNo, pageSize, keyword));
  }

  @GetMapping("/stats")
  @PreAuthorize("hasRole('PLATFORM_ADMIN')")
  public ApiResponse<UserStatsResponse> stats() {
    return ApiResponse.ok(userService.stats());
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasAnyRole('TENANT_ADMIN', 'PLATFORM_ADMIN')")
  public ApiResponse<UserResponse> update(
      @PathVariable String id,
      @Valid @RequestBody UserUpdateRequest request
  ) {
    return ApiResponse.ok(userService.update(id, request));
  }

  @PostMapping("/{id}/reset-password")
  @PreAuthorize("hasAnyRole('TENANT_ADMIN', 'PLATFORM_ADMIN')")
  public ApiResponse<Void> resetPassword(
      @PathVariable String id,
      @RequestBody java.util.Map<String, String> body
  ) {
    String newPassword = body.getOrDefault("newPassword", "");
    userService.resetPassword(id, newPassword);
    return ApiResponse.ok();
  }

  @PostMapping("/{id}/promote")
  @PreAuthorize("hasAnyRole('TENANT_ADMIN', 'PLATFORM_ADMIN')")
  public ApiResponse<UserResponse> promote(@PathVariable String id) {
    return ApiResponse.ok(userService.promoteToTenantAdmin(id));
  }

  @PostMapping("/{id}/demote")
  @PreAuthorize("hasAnyRole('TENANT_ADMIN', 'PLATFORM_ADMIN')")
  public ApiResponse<UserResponse> demote(@PathVariable String id) {
    return ApiResponse.ok(userService.demoteToTenantMember(id));
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasAnyRole('TENANT_ADMIN', 'PLATFORM_ADMIN')")
  public ApiResponse<Void> delete(@PathVariable String id) {
    userService.delete(id);
    return ApiResponse.ok();
  }
}
