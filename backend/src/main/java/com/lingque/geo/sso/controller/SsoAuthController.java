package com.lingque.geo.sso.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.sso.dto.SsoProviderInfo;
import com.lingque.geo.sso.service.SsoOidcService;
import com.lingque.geo.sso.service.SsoOidcService.SsoLoginResult;
import com.lingque.geo.auth.AuthCookieService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;

@RestController
@RequestMapping("/sso")
public class SsoAuthController {

  private final SsoOidcService ssoOidcService;
  private final AuthCookieService authCookieService;

  @Value("${lingque.backend-base-url}")
  private String backendBaseUrl;

  public SsoAuthController(SsoOidcService ssoOidcService, AuthCookieService authCookieService) {
    this.ssoOidcService = ssoOidcService;
    this.authCookieService = authCookieService;
  }

  /** 登录页拉取可用的 SSO 提供方（公开） */
  @GetMapping("/providers")
  public ApiResponse<List<SsoProviderInfo>> providers() {
    return ApiResponse.ok(ssoOidcService.availableProviders());
  }

  /** 跳转到 IdP 授权页（公开），浏览器跟随 302 */
  @GetMapping("/login/{providerId}")
  public void authorize(@PathVariable Long providerId, HttpServletResponse response) throws Exception {
    String url = ssoOidcService.buildAuthorizeUrl(providerId, backendBaseUrl);
    response.sendRedirect(url);
  }

  /** IdP 回调：换 token 并登录，最后 302 到前端落地页（公开） */
  @GetMapping("/callback")
  public void callback(
      @RequestParam(required = false) String code,
      @RequestParam(required = false) String state,
      @RequestParam(required = false) String error,
      @RequestParam(required = false) String error_description,
      HttpServletRequest request,
      HttpServletResponse response) throws Exception {
    if (error != null) {
      throw new BizException("SSO 授权被拒绝：" + (error_description != null ? error_description : error));
    }
    String redirectUrl = ssoOidcService.handleCallback(code, state, backendBaseUrl);
    response.sendRedirect(redirectUrl);
  }

  @PostMapping("/exchange")
  public ApiResponse<SsoLoginResult> exchange(@RequestBody SsoExchangeRequest request, HttpServletResponse response) {
    SsoLoginResult result = ssoOidcService.exchangeLoginCode(request.code());
    authCookieService.set(response, result.token());
    return ApiResponse.ok(new SsoLoginResult("", result.username()));
  }

  public record SsoExchangeRequest(String code) {}
}
