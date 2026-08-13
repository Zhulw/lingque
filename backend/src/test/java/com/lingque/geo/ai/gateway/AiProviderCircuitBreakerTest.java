package com.lingque.geo.ai.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class AiProviderCircuitBreakerTest {

  @Test
  void opensAfterFailureThresholdAndAllowsOneHalfOpenProbe() {
    MutableClock clock = new MutableClock();
    AiProviderCircuitBreaker breaker = new AiProviderCircuitBreaker(
        Duration.ofSeconds(30), Duration.ofSeconds(30), 4, 0.5, clock);

    breaker.recordSuccess("deepseek");
    breaker.recordFailure("deepseek");
    breaker.recordFailure("deepseek");
    breaker.recordFailure("deepseek");

    assertThat(breaker.state("deepseek")).isEqualTo("OPEN");
    assertThat(breaker.tryAcquire("deepseek")).isFalse();

    clock.advance(Duration.ofSeconds(31));
    assertThat(breaker.tryAcquire("deepseek")).isTrue();
    assertThat(breaker.tryAcquire("deepseek")).isFalse();
    breaker.recordSuccess("deepseek");
    assertThat(breaker.state("deepseek")).isEqualTo("CLOSED");
  }

  private static final class MutableClock extends Clock {
    private Instant instant = Instant.parse("2026-08-13T00:00:00Z");
    void advance(Duration duration) { instant = instant.plus(duration); }
    @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
    @Override public Clock withZone(ZoneId zone) { return this; }
    @Override public Instant instant() { return instant; }
  }
}
