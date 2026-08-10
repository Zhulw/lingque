package com.lingque.geo.auth;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class ApiKeyRateLimiter {
  private final Map<Long, Counter> counters = new ConcurrentHashMap<>();

  public boolean tryAcquire(Long keyId, Integer limit, String period) {
    if (keyId == null || limit == null || limit <= 0) return false;
    long windowMs = switch (period == null ? "HOUR" : period.toUpperCase()) {
      case "MINUTE" -> Duration.ofMinutes(1).toMillis();
      case "DAY" -> Duration.ofDays(1).toMillis();
      default -> Duration.ofHours(1).toMillis();
    };
    Counter counter = counters.computeIfAbsent(keyId, ignored -> new Counter(System.currentTimeMillis()));
    synchronized (counter) {
      long now = System.currentTimeMillis();
      if (now - counter.startedAt >= windowMs) { counter.startedAt = now; counter.count = 0; }
      if (counter.count >= limit) return false;
      counter.count++;
      return true;
    }
  }

  private static final class Counter {
    private long startedAt;
    private int count;
    private Counter(long startedAt) { this.startedAt = startedAt; }
  }
}
