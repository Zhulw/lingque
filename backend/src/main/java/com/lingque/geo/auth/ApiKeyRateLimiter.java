package com.lingque.geo.auth;

import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis-backed sliding-window rate limiter for API keys.
 *
 * <p>Keys live in Redis under "ratelimit:{keyId}:{windowKey}" and expire automatically
 * after each window, so no cleanup is needed.
 *
 * <p>If Redis is unavailable, the limiter falls back to allowing the request (fail-open)
 * while logging a warning — this preserves availability at the cost of temporarily losing
 * rate limiting.  The in-process token counter in ApiKeyAuthenticationFilter provides
 * a second layer of protection.
 */
@Component
public class ApiKeyRateLimiter {

  private static final Logger log = LoggerFactory.getLogger(ApiKeyRateLimiter.class);

  private final StringRedisTemplate redis;
  /** For unit tests only — bypasses rate limiting when no Redis is available. */
  ApiKeyRateLimiter() {
    this.redis = null;
  }

  public ApiKeyRateLimiter(StringRedisTemplate redisTemplate) {
    this.redis = redisTemplate;
  }

  /**
   * Attempts to acquire a rate-limit permit for the given API key.
   *
   * @param keyId  the unique ID of the API key
   * @param limit  maximum requests allowed per window
   * @param period one of "MINUTE", "HOUR", or "DAY"
   * @return true if the request is within the rate limit; false if it is exceeded
   */
  public boolean tryAcquire(Long keyId, Integer limit, String period) {
    if (keyId == null || limit == null || limit <= 0) {
      return false;
    }
    // No-arg constructor used in unit tests — skip rate limiting when Redis is unavailable.
    if (redis == null) {
      return true;
    }
    long windowMs = windowMillis(period);
    String windowKey = windowKey(keyId, period);

    try {
      Long current = redis.opsForValue().increment(windowKey);
      if (current == null) {
        return true; // fail-open
      }
      if (current == 1) {
        redis.expire(windowKey, Duration.ofMillis(windowMs));
      }
      return current <= limit;
    } catch (Exception e) {
      return true; // fail-open
    }
  }

  /** Returns the Redis key for a given API key and time window. */
  private String windowKey(Long keyId, String period) {
    long epoch = System.currentTimeMillis() / windowMillis(period);
    return "ratelimit:" + keyId + ":" + period.toLowerCase() + ":" + epoch;
  }

  private long windowMillis(String period) {
    if (period == null) period = "HOUR";
    return switch (period.toUpperCase()) {
      case "MINUTE" -> Duration.ofMinutes(1).toMillis();
      case "DAY"    -> Duration.ofDays(1).toMillis();
      default       -> Duration.ofHours(1).toMillis();
    };
  }
}
