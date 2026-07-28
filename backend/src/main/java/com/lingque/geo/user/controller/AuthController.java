package com.lingque.geo.user.controller;

import com.lingque.geo.auth.JwtService;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.service.CaptchaService;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.user.dto.LoginRequest;
import com.lingque.geo.user.dto.LoginResponse;
import com.lingque.geo.user.dto.UserResponse;
import com.lingque.geo.user.service.SysUserService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

  private final SysUserService userService;
  private final JwtService jwtService;
  private final TenantGuard tenantGuard;
  private final CaptchaService captchaService;

  public AuthController(SysUserService userService,
                        JwtService jwtService,
                        TenantGuard tenantGuard,
                        CaptchaService captchaService) {
    this.userService = userService;
    this.jwtService = jwtService;
    this.tenantGuard = tenantGuard;
    this.captchaService = captchaService;
  }

  @GetMapping("/captcha/slider")
  public ApiResponse<CaptchaService.SliderCaptchaData> getSliderCaptcha() {
    return ApiResponse.ok(captchaService.generateSliderCaptcha());
  }

  @PostMapping("/captcha/verify")
  public ApiResponse<CaptchaService.CaptchaVerifyResult> verifyCaptcha(@RequestBody Map<String, Object> body) {
    String sessionId = String.valueOf(body.getOrDefault("sessionId", ""));
    int moveX = Integer.parseInt(String.valueOf(body.getOrDefault("moveX", 0)));
    return ApiResponse.ok(captchaService.verifySlider(sessionId, moveX));
  }

  @PostMapping("/login")
  public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
    if (request.captchaToken() == null || request.captchaToken().isBlank() || !captchaService.validateCaptchaToken(request.captchaToken())) {
      throw new com.lingque.geo.common.exception.BizException("验证码校验失败，请重新完成滑块验证");
    }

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
