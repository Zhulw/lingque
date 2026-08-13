package com.lingque.geo.common.health;

import com.lingque.geo.ai.gateway.AiProviderCircuitBreaker;
import java.util.Map;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/** Reports provider circuit state without making health checks call external APIs. */
@Component("aiProviders")
public class AiProvidersHealthIndicator implements HealthIndicator {
  private final AiProviderCircuitBreaker circuitBreaker;

  public AiProvidersHealthIndicator(AiProviderCircuitBreaker circuitBreaker) {
    this.circuitBreaker = circuitBreaker;
  }

  @Override
  public Health health() {
    Map<String, String> states = circuitBreaker.states();
    long open = states.values().stream().filter("OPEN"::equals).count();
    return Health.up()
        .withDetail("status", open > 0 ? "DEGRADED" : "AVAILABLE")
        .withDetail("openProviders", open)
        .withDetail("circuits", states)
        .build();
  }
}
