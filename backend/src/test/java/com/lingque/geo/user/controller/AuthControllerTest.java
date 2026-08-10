package com.lingque.geo.user.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lingque.geo.auth.JwtService;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.LoginRateLimiter;
import com.lingque.geo.auth.AuthCookieService;
import com.lingque.geo.auth.captcha.CaptchaProperties;
import com.lingque.geo.auth.captcha.CaptchaVerifier;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.user.dto.LoginRequest;
import com.lingque.geo.user.dto.LoginResponse;
import com.lingque.geo.user.dto.UserResponse;
import com.lingque.geo.user.service.SysUserService;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

  @Mock
  private SysUserService userService;
  @Mock
  private JwtService jwtService;
  @Mock
  private TenantGuard tenantGuard;
  @Mock
  private CaptchaVerifier captchaVerifier;

  private CaptchaProperties captchaProperties;
  private AuthController controller;

  @BeforeEach
  void setUp() {
    captchaProperties = new CaptchaProperties();
    captchaProperties.setEnabled(true);
    captchaProperties.setProvider("aliyun");
    captchaProperties.setRegion("cn");
    captchaProperties.setPrefix("public-prefix");
    captchaProperties.setSceneId("public-scene-id");
    controller = new AuthController(
        userService,
        jwtService,
        tenantGuard,
        captchaVerifier,
        captchaProperties,
        new LoginRateLimiter(),
        new AuthCookieService()
    );
  }

  @Test
  void exposesOnlyPublicCaptchaConfiguration() {
    ApiResponse<AuthController.CaptchaPublicConfig> response = controller.getCaptchaConfig();

    assertEquals("public-prefix", response.data().prefix());
    assertEquals("public-scene-id", response.data().sceneId());
  }

  @Test
  void verifiesCaptchaBeforeIssuingJwt() {
    LoginRequest request = new LoginRequest("admin", "strong-password", "opaque-param");
    UserResponse user = new UserResponse(
        1L,
        null,
        "admin",
        null,
        null,
        "Administrator",
        "PLATFORM_ADMIN",
        "ACTIVE",
        OffsetDateTime.now(),
        OffsetDateTime.now()
    );
    when(userService.login(request)).thenReturn(new LoginResponse(null, user));
    when(jwtService.generateToken("admin", 1L, null, "PLATFORM_ADMIN")).thenReturn("jwt-token");

    MockHttpServletResponse httpResponse = new MockHttpServletResponse();
    ApiResponse<LoginResponse> response = controller.login(request, new MockHttpServletRequest(), httpResponse);

    verify(captchaVerifier).verify("opaque-param");
    assertEquals("", response.data().token());
    assertEquals(true, httpResponse.getHeader("Set-Cookie").contains("HttpOnly"));
  }
}
