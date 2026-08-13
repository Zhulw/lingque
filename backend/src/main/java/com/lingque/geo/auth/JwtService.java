package com.lingque.geo.auth;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Centralised JWT service.  All token operations go through this class so that
 * cross-cutting concerns (jti blacklist, key validation) are enforced in one place.
 */
@Service
public class JwtService {

  private static final int MIN_SECRET_BYTES = 32; // at least 256 bits for HS384
  private static final Duration TOKEN_BLACKLIST_TTL = Duration.ofHours(25);

  private final String secret;
  private final Long expiration;
  private final StringRedisTemplate redisTemplate;
  private final SecureRandom random = new SecureRandom();

  public JwtService(
          @Value("${lingque.jwt.secret}") String secret,
          @Value("${lingque.jwt.expiration:86400000}") Long expiration,
          StringRedisTemplate redisTemplate) {
    this.secret = secret;
    this.expiration = expiration;
    this.redisTemplate = redisTemplate;
  }

  @jakarta.annotation.PostConstruct
  public void validateSecret() {
    if (secret == null || secret.isBlank()) {
      throw new IllegalStateException(
          "JWT secret is not configured. Set lingque.jwt.secret " +
          "(env LINGQUE_JWT_SECRET) to at least " + MIN_SECRET_BYTES + " random bytes.");
    }
    byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
    if (keyBytes.length < MIN_SECRET_BYTES) {
      throw new IllegalStateException(
          "JWT secret is too short (" + keyBytes.length + " bytes). " +
          "HS384 requires at least " + MIN_SECRET_BYTES + " bytes.");
    }
  }

  // ── Token generation ────────────────────────────────────────────────────────

  /**
   * Generates a new JWT.  A unique jti is embedded as a claim.
   */
  public String generateToken(String username, Long userId, Long tenantId, String role) {
    Map<String, Object> claims = new HashMap<>();
    claims.put("userId", userId);
    if (tenantId != null) {
      claims.put("tenantId", tenantId);
    }
    claims.put("role", role);
    claims.put("jti", generateJti());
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

  // ── Token validation ───────────────────────────────────────────────────────

  /**
   * Returns true if the token is valid and has NOT been revoked.
   */
  public Boolean validateToken(String token, String username) {
    final String extractedUsername = extractUsername(token);
    if (!extractedUsername.equals(username) || isTokenExpired(token)) {
      return false;
    }
    return !isJtiRevoked(token);
  }

  /**
   * Revokes a token by adding its jti to the Redis blacklist until the token expires.
   * Safe to call multiple times (idempotent).
   */
  public void revokeToken(String token) {
    String jti = extractJti(token);
    if (jti == null) return;
    Date exp = extractExpiration(token);
    long ttlSeconds = exp == null ? expiration / 1000
                                  : Math.max(1, (exp.getTime() - System.currentTimeMillis()) / 1000);
    String key = "jwt:revoked:" + jti;
    redisTemplate.opsForValue().set(key, "1", Duration.ofSeconds(ttlSeconds));
  }

  private boolean isJtiRevoked(String token) {
    String jti = extractJti(token);
    if (jti == null) return false;
    return Boolean.TRUE.equals(redisTemplate.hasKey("jwt:revoked:" + jti));
  }

  // ── Claim extraction ────────────────────────────────────────────────────────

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

  public String extractJti(String token) {
    Claims claims = extractAllClaims(token);
    Object val = claims.get("jti");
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

  // ── Internal helpers ───────────────────────────────────────────────────────

  private SecretKey getSignKey() {
    byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
    return Keys.hmacShaKeyFor(keyBytes);
  }

  /** Generates a Base64-url-safe random 32-byte jti. */
  private String generateJti() {
    byte[] bytes = new byte[32];
    random.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }
}
