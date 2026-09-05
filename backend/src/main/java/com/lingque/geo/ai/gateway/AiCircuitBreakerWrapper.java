package com.lingque.geo.ai.gateway;

import com.lingque.geo.ai.config.AiCircuitBreakerConfig;
import com.lingque.geo.ai.exception.AiException;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * AI Provider 熔断器装饰器。
 */
@Component
public class AiCircuitBreakerWrapper {

    private static final Logger log = LoggerFactory.getLogger(AiCircuitBreakerWrapper.class);

    private final CircuitBreakerRegistry registry;

    public AiCircuitBreakerWrapper(CircuitBreakerRegistry circuitBreakerRegistry) {
        this.registry = circuitBreakerRegistry;
    }

    public AiChatResponse execute(String providerCode,
                                  AiScenario scenario,
                                  AiChatRequest request,
                                  Supplier<AiChatResponse> supplier) {
        String cbName = AiCircuitBreakerConfig.toCbName(providerCode);
        CircuitBreaker cb = registry.circuitBreaker(cbName);

        try {
            // 直接委托给 resilience4j 执行，以便在 OPEN 超时后自动转入 HALF_OPEN 试探恢复
            return cb.executeSupplier(supplier);
        } catch (CallNotPermittedException e) {
            log.warn("AI 熔断器拒绝调用（熔断保护中，将自动探测恢复） | provider={} | scenario={}", providerCode, scenario);
            throw new AiException(
                    "AI Provider " + providerCode + " 熔断保护中，请稍后重试（系统将自动探测恢复）",
                    providerCode,
                    scenario,
                    503,
                    true,
                    0L
            );
        }
    }

    public CircuitBreaker.State getState(String providerCode) {
        String cbName = AiCircuitBreakerConfig.toCbName(providerCode);
        return registry.circuitBreaker(cbName).getState();
    }

    public void reset(String providerCode) {
        String cbName = AiCircuitBreakerConfig.toCbName(providerCode);
        registry.circuitBreaker(cbName).reset();
        log.info("AI 熔断器已重置 | provider={}", providerCode);
    }

    public void resetAll() {
        registry.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
        log.info("所有 AI 熔断器已重置为 CLOSED");
    }
}
