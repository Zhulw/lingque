package com.lingque.geo.referral.controller;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/** Lightweight per-IP and article guard for the public analytics beacon. */
@Component
public class ReferralBeaconRateLimiter {

    private static final int MAX_REQUESTS_PER_MINUTE = 120;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public boolean tryAcquire(String ip, Long articleId) {
        long minute = Instant.now().getEpochSecond() / 60;
        String key = (ip == null || ip.isBlank() ? "unknown" : ip) + ':' + articleId;
        Window window = windows.compute(key, (ignored, current) -> {
            if (current == null || current.minute != minute) return new Window(minute);
            current.count.incrementAndGet();
            return current;
        });
        if (windows.size() > 20_000) {
            windows.entrySet().removeIf(entry -> entry.getValue().minute < minute - 2);
        }
        return window.count.get() <= MAX_REQUESTS_PER_MINUTE;
    }

    private static final class Window {
        private final long minute;
        private final AtomicInteger count = new AtomicInteger(1);

        private Window(long minute) {
            this.minute = minute;
        }
    }
}
