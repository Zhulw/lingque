package com.lingque.geo.ai.gateway;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Lightweight provider-level circuit breaker. It keeps no customer data and is
 * intentionally local to an application instance so a broken provider cannot
 * exhaust all servlet and AI worker threads.
 */
@Component
public class AiProviderCircuitBreaker {

  private final Map<String, Circuit> circuits = new ConcurrentHashMap<>();
  private final Duration window;
  private final Duration openDuration;
  private final int minimumCalls;
  private final double failureRateThreshold;
  private final Clock clock;

  public AiProviderCircuitBreaker(
      @Value("${lingque.ai.circuit-breaker.window:30s}") Duration window,
      @Value("${lingque.ai.circuit-breaker.open-duration:30s}") Duration openDuration,
      @Value("${lingque.ai.circuit-breaker.minimum-calls:5}") int minimumCalls,
      @Value("${lingque.ai.circuit-breaker.failure-rate-threshold:0.5}") double failureRateThreshold) {
    this(window, openDuration, minimumCalls, failureRateThreshold, Clock.systemUTC());
  }

  AiProviderCircuitBreaker(Duration window, Duration openDuration, int minimumCalls,
                           double failureRateThreshold, Clock clock) {
    this.window = window;
    this.openDuration = openDuration;
    this.minimumCalls = Math.max(1, minimumCalls);
    this.failureRateThreshold = Math.max(0.01, Math.min(1.0, failureRateThreshold));
    this.clock = clock;
  }

  public boolean tryAcquire(String provider) {
    return circuit(provider).tryAcquire(clock.millis());
  }

  public void recordSuccess(String provider) {
    circuit(provider).record(clock.millis(), true);
  }

  public void recordFailure(String provider) {
    circuit(provider).record(clock.millis(), false);
  }

  public String state(String provider) {
    return circuit(provider).state(clock.millis());
  }

  public Map<String, String> states() {
    long now = clock.millis();
    Map<String, String> snapshot = new TreeMap<>();
    circuits.forEach((provider, circuit) -> snapshot.put(provider, circuit.state(now)));
    return Map.copyOf(snapshot);
  }

  private Circuit circuit(String provider) {
    String key = provider == null || provider.isBlank() ? "unknown" : provider.toLowerCase();
    return circuits.computeIfAbsent(key, ignored -> new Circuit());
  }

  private final class Circuit {
    private final Deque<Outcome> outcomes = new ArrayDeque<>();
    private long openUntil;
    private boolean halfOpenProbe;

    synchronized boolean tryAcquire(long now) {
      prune(now);
      if (openUntil == 0) return true;
      if (now < openUntil) return false;
      if (halfOpenProbe) return false;
      halfOpenProbe = true;
      return true;
    }

    synchronized void record(long now, boolean success) {
      if (halfOpenProbe) {
        halfOpenProbe = false;
        if (success) {
          outcomes.clear();
          openUntil = 0;
        } else {
          openUntil = now + openDuration.toMillis();
        }
        return;
      }
      prune(now);
      outcomes.addLast(new Outcome(now, success));
      if (success || outcomes.size() < minimumCalls) return;
      long failures = outcomes.stream().filter(outcome -> !outcome.success()).count();
      if ((double) failures / outcomes.size() >= failureRateThreshold) {
        openUntil = now + openDuration.toMillis();
      }
    }

    synchronized String state(long now) {
      if (openUntil == 0) return "CLOSED";
      if (now < openUntil) return "OPEN";
      return "HALF_OPEN";
    }

    private void prune(long now) {
      long cutoff = now - window.toMillis();
      while (!outcomes.isEmpty() && outcomes.getFirst().timestamp() < cutoff) {
        outcomes.removeFirst();
      }
    }
  }

  private record Outcome(long timestamp, boolean success) {}
}
