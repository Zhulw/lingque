package com.lingque.geo.auth;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

  @Value("${lingque.jwt.secret:my-secret-key-for-lingque-geo-platform-at-least-256-bits-long}")
  private String secret;

  @Value("${lingque.jwt.expiration:86400000}")
  private Long expiration;

  public String extractUsername(String token) {
    return extractClaim(token, Claims::getSubject);
  }

  public Long extractUserId(String token) {
    Claims claims = extractAllClaims(token);
    Object val = claims.get("userId");
    if (val instanceof Number number) {
      return number.longValue();
    }
    if (val != null) {
      try {
        return Long.parseLong(val.toString());
      } catch (Exception ignored) {}
    }
    return null;
  }

  public Long extractTenantId(String token) {
    Claims claims = extractAllClaims(token);
    Object val = claims.get("tenantId");
    if (val instanceof Number number) {
      return number.longValue();
    }
    if (val != null) {
      try {
        return Long.parseLong(val.toString());
      } catch (Exception ignored) {}
    }
    return null;
  }

  public String extractRole(String token) {
    Claims claims = extractAllClaims(token);
    Object val = claims.get("role");
    return val != null ? val.toString() : null;
  }

  public Date extractExpiration(String token) {
    return extractClaim(token, Claims::getExpiration);
  }

  public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
    final Claims claims = extractAllClaims(token);
    return claimsResolver.apply(claims);
  }

  private Claims extractAllClaims(String token) {
    return Jwts.parser()
        .verifyWith(getSignKey())
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }

  private Boolean isTokenExpired(String token) {
    return extractExpiration(token).before(new Date());
  }

  public Boolean validateToken(String token, String username) {
    final String extractedUsername = extractUsername(token);
    return (extractedUsername.equals(username) && !isTokenExpired(token));
  }

  public String generateToken(String username, Long userId, Long tenantId, String role) {
    Map<String, Object> claims = new HashMap<>();
    claims.put("userId", userId);
    if (tenantId != null) {
      claims.put("tenantId", tenantId);
    }
    claims.put("role", role);
    return createToken(claims, username);
  }

  private String createToken(Map<String, Object> claims, String subject) {
    return Jwts.builder()
        .claims(claims)
        .subject(subject)
        .issuedAt(new Date(System.currentTimeMillis()))
        .expiration(new Date(System.currentTimeMillis() + expiration))
        .signWith(getSignKey())
        .compact();
  }

  private SecretKey getSignKey() {
    byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
    return Keys.hmacShaKeyFor(keyBytes);
  }
}
