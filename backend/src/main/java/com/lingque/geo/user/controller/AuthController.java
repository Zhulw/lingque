package com.lingque.geo.user.controller;

import com.lingque.geo.auth.JwtService;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.LoginRateLimiter;
import com.lingque.geo.auth.AuthCookieService;
import com.lingque.geo.auth.captcha.CaptchaProperties;
import com.lingque.geo.auth.captcha.CaptchaVerifier;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.user.dto.LoginRequest;
import com.lingque.geo.user.dto.LoginResponse;
import com.lingque.geo.user.dto.UserResponse;
import com.lingque.geo.user.service.SysUserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/auth")
public class AuthController {

  private final SysUserService userService;
  private final JwtService jwtService;
  private final TenantGuard tenantGuard;
  private final CaptchaVerifier captchaVerifier;
  private final CaptchaProperties captchaProperties;
  private final LoginRateLimiter loginRateLimiter;
  private final AuthCookieService authCookieService;

  public AuthController(SysUserService userService,
                        JwtService jwtService,
                        TenantGuard tenantGuard,
                        CaptchaVerifier captchaVerifier,
                        CaptchaProperties captchaProperties,
                        LoginRateLimiter loginRateLimiter,
                        AuthCookieService authCookieService) {
    this.userService = userService;
    this.jwtService = jwtService;
    this.tenantGuard = tenantGuard;
    this.captchaVerifier = captchaVerifier;
    this.captchaProperties = captchaProperties;
    this.loginRateLimiter = loginRateLimiter;
    this.authCookieService = authCookieService;
  }

  @GetMapping("/captcha/config")
  public ApiResponse<CaptchaPublicConfig> getCaptchaConfig() {
    return ApiResponse.ok(new CaptchaPublicConfig(
        captchaProperties.isEnabled(),
        captchaProperties.getProvider(),
        captchaProperties.getRegion(),
        captchaProperties.getPrefix(),
        captchaProperties.getSceneId()
    ));
  }

  @PostMapping("/login")
  public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest,
                                          HttpServletResponse httpResponse) {
    String ip = clientIp(httpRequest);
    loginRateLimiter.check(ip, request.username());

    try {
      captchaVerifier.verify(request.captchaVerifyParam());
    } catch (BizException ex) {
      loginRateLimiter.recordFailure(ip, request.username());
      throw ex;
    }

    LoginResponse response;
    try {
      response = userService.login(request);
    } catch (BizException ex) {
      loginRateLimiter.recordFailure(ip, request.username());
      throw new BizException("账号或密码错误");
    }
    loginRateLimiter.recordSuccess(ip, request.username());
    String token = jwtService.generateToken(
        response.user().username(),
        response.user().id(),
        response.user().tenantId(),
        response.user().role()
    );
    authCookieService.set(httpResponse, token);
    return ApiResponse.ok(new LoginResponse("", response.user()));
  }

  @PostMapping("/logout")
  public ApiResponse<Void> logout(HttpServletResponse response) {
    authCookieService.clear(response);
    return ApiResponse.ok();
  }

  @GetMapping("/me")
  public ApiResponse<UserResponse> getCurrentUser() {
    Long userId = tenantGuard.requireUserId();
    return ApiResponse.ok(userService.getCurrentUser(userId));
  }

  private String clientIp(HttpServletRequest request) {
    String forwarded = request.getHeader("X-Forwarded-For");
    if (forwarded != null && !forwarded.isBlank()) return forwarded.split(",", 2)[0].trim();
    return request.getRemoteAddr();
  }

  public record CaptchaPublicConfig(
      boolean enabled,
      String provider,
      String region,
      String prefix,
      String sceneId
  ) {}
}
