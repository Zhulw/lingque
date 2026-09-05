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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
      // 验证码未启用时允许免验证码登录（如测试环境、新客户初始部署），启用后强制校验
      if (captchaProperties.isEnabled()) {
        captchaVerifier.verify(request.captchaVerifyParam());
      }
    } catch (BizException ex) {
      loginRateLimiter.recordFailure(ip, request.username());
      throw ex;
    }

    LoginResponse response;
    try {
      response = userService.login(request);
    } catch (BizException ex) {
      loginRateLimiter.recordFailure(ip, request.username());
      // 保留已通过密码校验后的账号状态提示（例如未绑定租户），
      // 其余认证失败继续使用统一文案，避免泄露账号是否存在。
      if (ex.getCode() != 400) {
        throw ex;
      }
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
  public ApiResponse<Void> logout(HttpServletRequest request, HttpServletResponse response) {
    // Extract the JWT from the HttpOnly cookie and revoke its jti in Redis.
    // The browser automatically sends the cookie; the Authorization header is not used.
    String token = null;
    jakarta.servlet.http.Cookie[] cookies = request.getCookies();
    if (cookies != null) {
      for (jakarta.servlet.http.Cookie c : cookies) {
        if (AuthCookieService.COOKIE_NAME.equals(c.getName())) {
          token = c.getValue();
          break;
        }
      }
    }
    if (token != null && !token.isBlank()) {
      try {
        jwtService.revokeToken(token);
      } catch (Exception e) {
        // Best-effort revocation — clear the cookie even if revocation fails.
      }
    }
    authCookieService.clear(response);
    return ApiResponse.ok();
  }

  @GetMapping("/me")
  public ApiResponse<UserResponse> getCurrentUser() {
    Long userId = tenantGuard.requireUserId();
    return ApiResponse.ok(userService.getCurrentUser(userId));
  }

  @PutMapping("/profile")
  public ApiResponse<UserResponse> updateSelfProfile(@Valid @RequestBody UpdateSelfProfileRequest request) {
    Long userId = tenantGuard.requireUserId();
    return ApiResponse.ok(userService.updateSelfProfile(
        userId, request.realName(), request.email(), request.phone()));
  }

  public record UpdateSelfProfileRequest(
      @Size(max = 100, message = "姓名长度不能超过 100 位") String realName,
      @jakarta.validation.constraints.Email(message = "邮箱格式不正确") String email,
      @Size(max = 30, message = "手机号长度不能超过 30 位") String phone
  ) {}

  @PostMapping("/password")
  public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
    Long userId = tenantGuard.requireUserId();
    userService.changePassword(userId, request.oldPassword(), request.newPassword());
    return ApiResponse.ok();
  }

  public record ChangePasswordRequest(
      @NotBlank(message = "原密码不能为空") String oldPassword,
      @NotBlank(message = "新密码不能为空")
      @Size(min = 6, max = 72, message = "新密码长度需在 6-72 位之间") String newPassword
  ) {}

  /**
   * Extracts the real client IP.
   *
   * <p>X-Forwarded-For is only trusted when the immediate peer is a known proxy.
   * In production this must be enforced by the reverse-proxy (nginx / ingress)
   * — this method falls back to RemoteAddr when no trusted proxy is detected.
   */
  private String clientIp(HttpServletRequest request) {
    String remoteAddr = request.getRemoteAddr();

    // Trust X-Forwarded-For only when the immediate hop is localhost / an RFC-1918
    // address (assumed to be the reverse proxy on the same host or private network).
    // Any request appearing to come from a public IP directly is treated as spoofed.
    if (remoteAddr != null
            && (remoteAddr.startsWith("127.")
                || remoteAddr.startsWith("10.")
                || remoteAddr.startsWith("192.168.")
                || remoteAddr.equals("0:0:0:0:0:0:0:1")
                || remoteAddr.equals("::1")
                || remoteAddr.startsWith("172."))) {
      String forwarded = request.getHeader("X-Forwarded-For");
      if (forwarded != null && !forwarded.isBlank()) {
        return forwarded.split(",", 2)[0].trim();
      }
    }

    // Fallback: use X-Real-IP if set by nginx (only trusted when RemoteAddr is a known proxy)
    String realIp = request.getHeader("X-Real-IP");
    if (realIp != null && !realIp.isBlank()) {
      return realIp.trim();
    }

    return remoteAddr != null ? remoteAddr : "unknown";
  }

  public record CaptchaPublicConfig(
      boolean enabled,
      String provider,
      String region,
      String prefix,
      String sceneId
  ) {}
}
