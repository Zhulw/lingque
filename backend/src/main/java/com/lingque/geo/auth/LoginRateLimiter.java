package com.lingque.geo.auth;

import com.lingque.geo.common.exception.BizException;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class LoginRateLimiter {
  private static final long WINDOW_MS = Duration.ofMinutes(15).toMillis();
  private static final int IP_LIMIT = 30;
  private static final int ACCOUNT_LIMIT = 10;
  private final Map<String, Counter> counters = new ConcurrentHashMap<>();

  public void check(String ip, String username) {
    if (count("ip:" + safe(ip)) >= IP_LIMIT || count("user:" + safe(username).toLowerCase(Locale.ROOT)) >= ACCOUNT_LIMIT) {
      throw new BizException("登录尝试过于频繁，请稍后再试");
    }
  }

  public void recordFailure(String ip, String username) {
    increment("ip:" + safe(ip));
    increment("user:" + safe(username).toLowerCase(Locale.ROOT));
  }

  public void recordSuccess(String ip, String username) {
    counters.remove("user:" + safe(username).toLowerCase(Locale.ROOT));
  }

  private int count(String key) {
    Counter counter = counters.get(key);
    if (counter == null) return 0;
    synchronized (counter) {
      if (System.currentTimeMillis() - counter.startedAt >= WINDOW_MS) {
        counters.remove(key, counter);
        return 0;
      }
      return counter.count;
    }
  }

  private void increment(String key) {
    counters.compute(key, (ignored, current) -> {
      long now = System.currentTimeMillis();
      if (current == null || now - current.startedAt >= WINDOW_MS) return new Counter(now, 1);
      current.count++;
      return current;
    });
  }

  private String safe(String value) { return value == null || value.isBlank() ? "unknown" : value.trim(); }

  private static final class Counter {
    private final long startedAt;
    private int count;
    private Counter(long startedAt, int count) { this.startedAt = startedAt; this.count = count; }
  }
}
