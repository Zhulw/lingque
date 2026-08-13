package com.lingque.geo.common.health;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/** Reports provider circuit state without calling an external AI API. */
@Component("aiProviders")
public class AiProvidersHealthIndicator implements HealthIndicator {
  private final CircuitBreakerRegistry registry;

  public AiProvidersHealthIndicator(CircuitBreakerRegistry registry) {
    this.registry = registry;
  }

  @Override
  public Health health() {
    Map<String, String> states = new LinkedHashMap<>();
    long openProviders = 0;
    for (CircuitBreaker circuit : registry.getAllCircuitBreakers()) {
      String state = circuit.getState().name();
      states.put(circuit.getName(), state);
      if (circuit.getState() == CircuitBreaker.State.OPEN
          || circuit.getState() == CircuitBreaker.State.FORCED_OPEN) {
        openProviders++;
      }
    }
    return Health.up()
        .withDetail("status", openProviders > 0 ? "DEGRADED" : "AVAILABLE")
        .withDetail("openProviders", openProviders)
        .withDetail("circuits", states)
        .build();
  }
}
