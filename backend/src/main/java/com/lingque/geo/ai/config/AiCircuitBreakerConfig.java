package com.lingque.geo.ai.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * AI Provider 熔断器配置。
 *
 * <p>每个 AI Provider 独立熔断器，故障时快速失败（100ms），避免线程阻塞。
 * <ul>
 *   <li>失败率 &gt; 50%（10 次调用中 5 次失败）→ OPEN</li>
 *   <li>OPEN 持续 30s → 半开（HALF_OPEN），放行 3 个试探请求</li>
 *   <li>试探成功率 &gt; 50% → CLOSED；失败 → 再次 OPEN</li>
 * </ul>
 */
@Configuration
public class AiCircuitBreakerConfig {

    private static final Logger log = LoggerFactory.getLogger(AiCircuitBreakerConfig.class);

    public static final String CB_DEEPSEEK   = "deepseek";
    public static final String CB_KIMI       = "kimi";
    public static final String CB_QWEN        = "qwen";
    public static final String CB_DOUBAO      = "doubao";
    public static final String CB_BAIDU       = "baidu";
    public static final String CB_HUNYUAN     = "hunyuan";
    public static final String CB_PERPLEXITY  = "perplexity";
    public static final String CB_CHATGPT     = "chatgpt";
    public static final String CB_CLAUDE      = "claude";
    public static final String CB_GEMINI      = "gemini";

    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry() {
        CircuitBreakerConfig defaultConfig = CircuitBreakerConfig.custom()
                .failureRateThreshold(50)
                .slowCallRateThreshold(80)
                .slowCallDurationThreshold(Duration.ofSeconds(30))
                .minimumNumberOfCalls(10)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .permittedNumberOfCallsInHalfOpenState(3)
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(10)
                .recordExceptions(
                        com.lingque.geo.ai.exception.AiException.class,
                        org.springframework.web.client.ResourceAccessException.class,
                        java.util.concurrent.TimeoutException.class
                )
                .build();

        CircuitBreakerRegistry registry = CircuitBreakerRegistry.of(defaultConfig);

        for (String provider : allProviders()) {
            CircuitBreaker cb = registry.circuitBreaker(provider);
            cb.getEventPublisher()
                    .onStateTransition(event -> log.warn(
                            "AI 熔断器状态变更 | provider={} | from={} | to={}",
                            event.getCircuitBreakerName(),
                            event.getStateTransition().getFromState(),
                            event.getStateTransition().getToState()))
                    .onFailureRateThresholdExceeded(event -> log.warn(
                            "AI 熔断器失败率超标 | provider={} | rate={}%",
                            event.getCircuitBreakerName(),
                            String.format("%.1f", event.getFailureRate())));
        }

        return registry;
    }

    public static String toCbName(String providerCode) {
        if (providerCode == null) return "unknown";
        return switch (providerCode.toLowerCase()) {
            case "deepseek"  -> CB_DEEPSEEK;
            case "kimi"      -> CB_KIMI;
            case "qwen"      -> CB_QWEN;
            case "doubao"    -> CB_DOUBAO;
            case "baidu", "ernie" -> CB_BAIDU;
            case "hunyuan"   -> CB_HUNYUAN;
            case "perplexity" -> CB_PERPLEXITY;
            case "chatgpt", "openai" -> CB_CHATGPT;
            case "claude", "anthropic" -> CB_CLAUDE;
            case "gemini", "google"   -> CB_GEMINI;
            default -> providerCode.toLowerCase();
        };
    }

    private static String[] allProviders() {
        return new String[]{
                CB_DEEPSEEK, CB_KIMI, CB_QWEN, CB_DOUBAO, CB_BAIDU,
                CB_HUNYUAN, CB_PERPLEXITY, CB_CHATGPT, CB_CLAUDE, CB_GEMINI
        };
    }
}
