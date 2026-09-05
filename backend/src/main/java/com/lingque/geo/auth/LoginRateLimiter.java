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

  /**
   * Atomically checks and increments the rate-limit counter.
   * Throws BizException if either IP or account exceeds its limit.
   * All successful logins also reset the IP counter.
   */
  public void check(String ip, String username) {
    String ipKey   = "ip:"   + safe(ip);
    String userKey = "user:" + safe(username).toLowerCase(Locale.ROOT);

    Counter ipCounter   = counters.computeIfAbsent(ipKey,   k -> new Counter(System.currentTimeMillis(), 0));
    Counter userCounter = counters.computeIfAbsent(userKey, k -> new Counter(System.currentTimeMillis(), 0));

    synchronized (ipCounter) {
      advanceWindow(ipCounter, ipKey);
      if (ipCounter.count >= IP_LIMIT) {
        throw new BizException("登录尝试过于频繁，请稍后再试");
      }
    }

    synchronized (userCounter) {
      advanceWindow(userCounter, userKey);
      if (userCounter.count >= ACCOUNT_LIMIT) {
        throw new BizException("登录尝试过于频繁，请稍后再试");
      }
    }
  }

  public void recordFailure(String ip, String username) {
    increment("ip:"   + safe(ip));
    increment("user:" + safe(username).toLowerCase(Locale.ROOT));
  }

  public void recordSuccess(String ip, String username) {
    // Reset both IP and account counters on successful login.
    counters.remove("ip:"   + safe(ip));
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

  private void advanceWindow(Counter counter, String key) {
    if (System.currentTimeMillis() - counter.startedAt >= WINDOW_MS) {
      counters.remove(key, counter);
    }
  }

  private void increment(String key) {
    Counter counter = counters.computeIfAbsent(key, k -> new Counter(System.currentTimeMillis(), 0));
    synchronized (counter) {
      long now = System.currentTimeMillis();
      if (now - counter.startedAt >= WINDOW_MS) {
        counter.count = 1;
        counter.startedAt = now;
      } else {
        counter.count++;
      }
    }
  }

  private String safe(String value) { return value == null || value.isBlank() ? "unknown" : value.trim(); }

  private static final class Counter {
    private volatile long startedAt;
    private int count;
    private Counter(long startedAt, int count) { this.startedAt = startedAt; this.count = count; }
  }
}
