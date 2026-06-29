package com.lingque.geo.user.controller;

import com.lingque.geo.auth.JwtService;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.user.dto.*;
import com.lingque.geo.user.service.SysUserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

  private final SysUserService userService;
  private final JwtService jwtService;

  public AuthController(SysUserService userService, JwtService jwtService) {
    this.userService = userService;
    this.jwtService = jwtService;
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

  @PostMapping("/register")
  public ApiResponse<UserResponse> register(@Valid @RequestBody UserCreateRequest request) {
    return ApiResponse.ok(userService.create(request));
  }
}
