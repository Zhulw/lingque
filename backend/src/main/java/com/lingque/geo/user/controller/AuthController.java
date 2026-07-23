package com.lingque.geo.user.controller;

import com.lingque.geo.auth.JwtService;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.user.dto.LoginRequest;
import com.lingque.geo.user.dto.LoginResponse;
import com.lingque.geo.user.dto.UserResponse;
import com.lingque.geo.user.service.SysUserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

  private final SysUserService userService;
  private final JwtService jwtService;
  private final TenantGuard tenantGuard;

  public AuthController(SysUserService userService, JwtService jwtService, TenantGuard tenantGuard) {
    this.userService = userService;
    this.jwtService = jwtService;
    this.tenantGuard = tenantGuard;
  }

  @PostMapping("/login")
  public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
    LoginResponse response = userService.login(request);
    String token = jwtService.generateToken(
        response.user().username(),
        response.user().id(),
        response.user().tenantId(),
        response.user().role()
    );
    return ApiResponse.ok(new LoginResponse(token, response.user()));
  }

  @GetMapping("/me")
  public ApiResponse<UserResponse> getCurrentUser() {
    Long userId = tenantGuard.requireUserId();
    return ApiResponse.ok(userService.getCurrentUser(userId));
  }
}
