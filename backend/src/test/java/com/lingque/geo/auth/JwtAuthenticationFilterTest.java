package com.lingque.geo.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class JwtAuthenticationFilterTest {

  @AfterEach
  void tearDown() {
    UserContext.clear();
  }

  @Test
  void rejectsQueryTokenAsAuthenticationForOrdinaryApi() throws Exception {
    JwtService jwtService = mock(JwtService.class);
    JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService);
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRequestURI("/api/v1/articles");
    request.addParameter("access_token", "token");
    MockHttpServletResponse response = new MockHttpServletResponse();
    AtomicReference<Long> tenantSeenByEndpoint = new AtomicReference<>();
    FilterChain chain = (req, res) -> tenantSeenByEndpoint.set(UserContext.getTenantId());

    filter.doFilter(request, response, chain);

    assertNull(tenantSeenByEndpoint.get());
    verifyNoInteractions(jwtService);
  }

  @Test
  void clearsStaleTenantContextEvenWhenRequestHasNoToken() throws Exception {
    UserContext.setTenantId(99L);
    JwtService jwtService = mock(JwtService.class);
    JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService);
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRequestURI("/api/v1/health");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, (req, res) -> {
    });

    assertNull(UserContext.getTenantId());
    verifyNoInteractions(jwtService);
  }

  @Test
  void acceptsQueryTokenForSseProgressAndClearsContextAfterRequest() throws Exception {
    JwtService jwtService = mock(JwtService.class);
    when(jwtService.extractUsername("token")).thenReturn("member");
    when(jwtService.validateToken("token", "member")).thenReturn(true);
    when(jwtService.extractUserId("token")).thenReturn(7L);
    when(jwtService.extractTenantId("token")).thenReturn(42L);
    when(jwtService.extractRole("token")).thenReturn("TENANT_MEMBER");

    JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService);
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRequestURI("/api/v1/crawler/tasks/100/progress");
    request.addParameter("access_token", "token");
    MockHttpServletResponse response = new MockHttpServletResponse();
    AtomicReference<Long> tenantSeenByEndpoint = new AtomicReference<>();
    FilterChain chain = (req, res) -> tenantSeenByEndpoint.set(UserContext.getTenantId());

    filter.doFilter(request, response, chain);

    assertEquals(42L, tenantSeenByEndpoint.get());
    assertNull(UserContext.getTenantId());
  }

  @Test
  void handlesExpiredOrInvalidJwtTokenGracefully() throws Exception {
    JwtService jwtService = mock(JwtService.class);
    when(jwtService.extractUsername("expired_token")).thenThrow(new RuntimeException("Token expired"));
    JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService);
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRequestURI("/api/v1/articles");
    request.addHeader("Authorization", "Bearer expired_token");
    MockHttpServletResponse response = new MockHttpServletResponse();
    AtomicReference<Long> tenantSeenByEndpoint = new AtomicReference<>();
    FilterChain chain = (req, res) -> tenantSeenByEndpoint.set(UserContext.getTenantId());

    filter.doFilter(request, response, chain);

    assertNull(tenantSeenByEndpoint.get());
    assertNull(UserContext.getTenantId());
  }
}
