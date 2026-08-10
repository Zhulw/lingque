package com.lingque.geo.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.api.service.ApiKeyService;
import com.lingque.geo.api.service.ApiKeyService.ApiKeyPrincipal;
import jakarta.servlet.FilterChain;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ApiKeyAuthenticationFilterTest {

  @AfterEach
  void tearDown() {
    UserContext.clear();
  }

  @Test
  void bindsApiKeyTenantOnlyForCurrentRequest() throws Exception {
    ApiKeyService apiKeyService = mock(ApiKeyService.class);
    when(apiKeyService.authenticate("key", "secret")).thenReturn(new ApiKeyPrincipal(7L, 42L, 1000, "HOUR"));
    ApiKeyAuthenticationFilter filter =
        new ApiKeyAuthenticationFilter(apiKeyService, new ObjectMapper(), new ApiKeyRateLimiter());

    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setServletPath("/api/public/health/score");
    request.addHeader("X-API-Key", "key");
    request.addHeader("X-API-Secret", "secret");
    MockHttpServletResponse response = new MockHttpServletResponse();
    AtomicReference<Long> tenantSeenByEndpoint = new AtomicReference<>();
    FilterChain chain = (req, res) -> tenantSeenByEndpoint.set(UserContext.getTenantId());

    filter.doFilter(request, response, chain);

    assertEquals(42L, tenantSeenByEndpoint.get());
    assertNull(UserContext.getTenantId());
    assertEquals(200, response.getStatus());
  }

  @Test
  void rejectsMissingApiCredentials() throws Exception {
    ApiKeyService apiKeyService = mock(ApiKeyService.class);
    ApiKeyAuthenticationFilter filter =
        new ApiKeyAuthenticationFilter(apiKeyService, new ObjectMapper(), new ApiKeyRateLimiter());
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setServletPath("/api/public/health/score");
    MockHttpServletResponse response = new MockHttpServletResponse();
    FilterChain chain = mock(FilterChain.class);

    filter.doFilter(request, response, chain);

    assertEquals(401, response.getStatus());
    verifyNoInteractions(apiKeyService, chain);
  }
}
