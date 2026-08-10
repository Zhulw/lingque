package com.lingque.geo.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.api.service.ApiKeyService;
import com.lingque.geo.api.service.ApiKeyService.ApiKeyPrincipal;
import com.lingque.geo.common.api.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

  private static final String PUBLIC_API_PREFIX = "/api/public/";

  private final ApiKeyService apiKeyService;
  private final ObjectMapper objectMapper;
  private final ApiKeyRateLimiter rateLimiter;

  public ApiKeyAuthenticationFilter(ApiKeyService apiKeyService, ObjectMapper objectMapper, ApiKeyRateLimiter rateLimiter) {
    this.apiKeyService = apiKeyService;
    this.objectMapper = objectMapper;
    this.rateLimiter = rateLimiter;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    String path = request.getServletPath();
    return path == null || !path.startsWith(PUBLIC_API_PREFIX);
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                  FilterChain filterChain) throws ServletException, IOException {
    String apiKey = request.getHeader("X-API-Key");
    String secret = request.getHeader("X-API-Secret");
    if (!StringUtils.hasText(apiKey) || !StringUtils.hasText(secret)) {
      writeUnauthorized(response);
      return;
    }

    ApiKeyPrincipal principal = apiKeyService.authenticate(apiKey, secret);
    if (principal == null) {
      writeUnauthorized(response);
      return;
    }
    if (!rateLimiter.tryAcquire(principal.keyId(), principal.rateLimit(), principal.rateLimitPeriod())) {
      response.setStatus(429);
      response.setContentType(MediaType.APPLICATION_JSON_VALUE);
      response.setCharacterEncoding("UTF-8");
      objectMapper.writeValue(response.getWriter(), ApiResponse.fail(429, "API 调用频率超出限制"));
      return;
    }

    Long previousUserId = UserContext.getUserId();
    Long previousTenantId = UserContext.getTenantId();
    String previousRole = UserContext.getRole();
    String previousUsername = UserContext.getUsername();
    Authentication previousAuthentication = SecurityContextHolder.getContext().getAuthentication();

    UserContext.clear();
    UserContext.setTenantId(principal.tenantId());
    UserContext.setRole("API_CLIENT");
    UserContext.setUsername("api-key");
    SecurityContextHolder.getContext().setAuthentication(
        new UsernamePasswordAuthenticationToken(
            "api-key",
            null,
            List.of(new SimpleGrantedAuthority("ROLE_API_CLIENT"))
        )
    );

    try {
      filterChain.doFilter(request, response);
    } finally {
      UserContext.clear();
      if (previousUserId != null) {
        UserContext.setUserId(previousUserId);
      }
      if (previousTenantId != null) {
        UserContext.setTenantId(previousTenantId);
      }
      if (previousRole != null) {
        UserContext.setRole(previousRole);
      }
      if (previousUsername != null) {
        UserContext.setUsername(previousUsername);
      }
      SecurityContextHolder.getContext().setAuthentication(previousAuthentication);
    }
  }

  private void writeUnauthorized(HttpServletResponse response) throws IOException {
    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding("UTF-8");
    objectMapper.writeValue(response.getWriter(), ApiResponse.fail(401, "API 凭证无效"));
  }
}
