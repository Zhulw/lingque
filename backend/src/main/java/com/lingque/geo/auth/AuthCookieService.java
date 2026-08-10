package com.lingque.geo.auth;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class AuthCookieService {
  public static final String COOKIE_NAME = "lingque_session";

  public void set(HttpServletResponse response, String token) {
    ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, token)
        .httpOnly(true).secure(true).sameSite("Strict").path("/api/v1")
        .maxAge(24 * 60 * 60).build();
    response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
  }

  public void clear(HttpServletResponse response) {
    ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, "")
        .httpOnly(true).secure(true).sameSite("Strict").path("/api/v1")
        .maxAge(0).build();
    response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
  }
}
