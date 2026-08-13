package com.lingque.geo.auth;

import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.HttpMethod;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

  private final JwtAuthenticationFilter jwtAuthenticationFilter;
  private final ApiKeyAuthenticationFilter apiKeyAuthenticationFilter;

  @Value("${lingque.cors.allowed-origins:*}")
  private String allowedOrigins;

  public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
                        ApiKeyAuthenticationFilter apiKeyAuthenticationFilter) {
    this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    this.apiKeyAuthenticationFilter = apiKeyAuthenticationFilter;
  }

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http
        .cors(cors -> cors.configurationSource(corsConfigurationSource()))
        .csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(session -> session
            .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/actuator/health", "/health", "/auth/login", "/auth/captcha/config", "/public/**",
                "/api/public/**", "/sso/**", "/acquisition/oauth/*/callback").permitAll()
            .requestMatchers(HttpMethod.GET, "/report/share/*").permitAll()
            .requestMatchers(HttpMethod.POST, "/recharge/orders/*/notify").permitAll()
            .anyRequest().authenticated())
        .exceptionHandling(exceptions -> exceptions
            .authenticationEntryPoint((request, response, authException) -> {
                if (response.isCommitted()) {
                  return;
                }
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":401,\"message\":\"未登录或登录已过期，请重新登录\",\"data\":null}");
            })
            .accessDeniedHandler((request, response, accessDeniedException) -> {
                if (response.isCommitted()) {
                  return;
                }
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":403,\"message\":\"无权执行该操作\",\"data\":null}");
            }))
        .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
        .addFilterAfter(apiKeyAuthenticationFilter, JwtAuthenticationFilter.class);

    return http.build();
  }

  @Bean
  public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration configuration = new CorsConfiguration();
    if ("*".equals(allowedOrigins)) {
      // SECURITY: when credentials (cookies) are required, a wildcard origin is not allowed
      // by the CORS spec.  Force the deployer to provide explicit origins.
      throw new IllegalStateException(
          "CORS allowed-origins must not be '*' when credentials are enabled. " +
          "Set CORS_ALLOWED_ORIGINS to a comma-separated list of explicit domains.");
    }
    List<String> origins = Arrays.stream(allowedOrigins.split(","))
        .map(String::trim)
        .filter(o -> !o.isEmpty())
        .toList();
    if (origins.isEmpty()) {
      throw new IllegalStateException(
          "CORS allowed-origins is empty. Set CORS_ALLOWED_ORIGINS to at least one domain.");
    }
    configuration.setAllowedOrigins(origins);
    configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
    configuration.setAllowedHeaders(List.of("*"));
    configuration.setAllowCredentials(true);
    configuration.setMaxAge(3600L);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    // The public attribution beacon is intentionally embeddable on verified customer
    // domains. It carries no cookie or credential and the service validates the random
    // site key against the configured page domain before accepting an event.
    CorsConfiguration publicBeacon = new CorsConfiguration();
    publicBeacon.setAllowedOriginPatterns(List.of("*"));
    publicBeacon.setAllowedMethods(List.of("POST", "OPTIONS"));
    publicBeacon.setAllowedHeaders(List.of("Content-Type"));
    publicBeacon.setAllowCredentials(false);
    publicBeacon.setMaxAge(3600L);
    source.registerCorsConfiguration("/public/analytics/referral/site-beacon", publicBeacon);
    source.registerCorsConfiguration("/**", configuration);
    return source;
  }

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }
}
