package com.lingque.geo.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  private final JwtService jwtService;

  public JwtAuthenticationFilter(JwtService jwtService) {
    this.jwtService = jwtService;
  }

  /**
   * SSE requests complete through an ASYNC dispatcher pass. The application is stateless, so the
   * security context from the initial request is not persisted for that pass. Re-authenticate the
   * async dispatch from the original Authorization header; otherwise Spring Security can reject the
   * completion after the event stream has already committed its response.
   */
  @Override
  protected boolean shouldNotFilterAsyncDispatch() {
    return false;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {
    try {
      String jwt = resolveToken(request);
      if (jwt != null) {
        try {
          String username = jwtService.extractUsername(jwt);
          if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            if (jwtService.validateToken(jwt, username)) {
              Long userId = jwtService.extractUserId(jwt);
              Long tenantId = jwtService.extractTenantId(jwt);
              String role = normalizeRole(jwtService.extractRole(jwt));

              UserContext.setUserId(userId);
              UserContext.setTenantId(tenantId);
              UserContext.setRole(role);
              UserContext.setUsername(username);

              UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                  username,
                  null,
                  List.of(new SimpleGrantedAuthority("ROLE_" + role))
              );
              authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
              SecurityContextHolder.getContext().setAuthentication(authToken);
            }
          }
        } catch (Exception e) {
          logger.debug("Invalid or expired JWT token: " + e.getMessage());
        }
      }

      filterChain.doFilter(request, response);
    } finally {
      UserContext.clear();
    }
  }

  private String resolveToken(HttpServletRequest request) {
    String authHeader = request.getHeader("Authorization");
    if (authHeader != null && authHeader.startsWith("Bearer ")) {
      return authHeader.substring(7);
    }
    return null;
  }

  private String normalizeRole(String role) {
    if (role == null || role.isBlank()) {
      return "UNKNOWN";
    }
    String normalized = role.trim().replace('-', '_').toUpperCase(Locale.ROOT);
    return switch (normalized) {
      case "ADMIN", "TENANT_ADMIN" -> "TENANT_ADMIN";
      case "CLIENT", "MEMBER", "TENANT_MEMBER" -> "TENANT_MEMBER";
      case "PLATFORM_ADMIN" -> "PLATFORM_ADMIN";
      default -> normalized;
    };
  }
}
