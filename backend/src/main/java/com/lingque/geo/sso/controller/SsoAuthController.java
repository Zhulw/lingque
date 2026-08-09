package com.lingque.geo.sso.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.sso.dto.SsoProviderInfo;
import com.lingque.geo.sso.service.SsoOidcService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/sso")
public class SsoAuthController {

  private final SsoOidcService ssoOidcService;

  public SsoAuthController(SsoOidcService ssoOidcService) {
    this.ssoOidcService = ssoOidcService;
  }

  /** 登录页拉取可用的 SSO 提供方（公开） */
  @GetMapping("/providers")
  public ApiResponse<List<SsoProviderInfo>> providers() {
    return ApiResponse.ok(ssoOidcService.availableProviders());
  }

  /** 跳转到 IdP 授权页（公开），浏览器跟随 302 */
  @GetMapping("/login/{providerType}")
  public void authorize(@PathVariable String providerType, HttpServletRequest request, HttpServletResponse response) throws Exception {
    String url = ssoOidcService.buildAuthorizeUrl(providerType, backendBase(request));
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
    String redirectUrl = ssoOidcService.handleCallback(code, state, backendBase(request));
    response.sendRedirect(redirectUrl);
  }

  private String backendBase(HttpServletRequest request) {
    String forwarded = request.getHeader("X-Forwarded-Proto");
    String scheme = forwarded != null ? forwarded : request.getScheme();
    int port = request.getServerPort();
    return scheme + "://" + request.getServerName() + (port == 80 || port == 443 ? "" : ":" + port);
  }
}
