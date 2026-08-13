package com.lingque.geo.ai.gateway;

import com.lingque.geo.ai.config.AiCircuitBreakerConfig;
import com.lingque.geo.ai.exception.AiException;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * AI Provider 熔断器装饰器。
 *
 * <p>在调用真正的 {@link com.lingque.geo.ai.provider.AiProvider#chat(AiChatRequest)} 之前，
 * 检查对应 Provider 的熔断器状态：
 * <ul>
 *   <li>CLOSED → 正常执行，失败率超标自动 OPEN</li>
 *   <li>OPEN → 抛出 {@link AiException}(retryable=true) 立即切换备用引擎</li>
 *   <li>HALF_OPEN → 允许最多 3 个试探请求，成功则 CLOSED，失败则再次 OPEN</li>
 * </ul>
 */
@Component
public class AiCircuitBreakerWrapper {

    private static final Logger log = LoggerFactory.getLogger(AiCircuitBreakerWrapper.class);

    private final CircuitBreakerRegistry registry;

    public AiCircuitBreakerWrapper(CircuitBreakerRegistry circuitBreakerRegistry) {
        this.registry = circuitBreakerRegistry;
    }

    /**
     * 用熔断器包装 Provider 调用。
     *
     * @param providerCode AI Provider 代码
     * @param scenario    调用场景
     * @param supplier    实际 Provider 的 chat 调用
     * @return AI 响应
     */
    public AiChatResponse execute(String providerCode,
                                  AiScenario scenario,
                                  AiChatRequest request,
                                  Supplier<AiChatResponse> supplier) {
        String cbName = AiCircuitBreakerConfig.toCbName(providerCode);
        CircuitBreaker cb = registry.circuitBreaker(cbName);

        if (cb.getState() == CircuitBreaker.State.OPEN) {
            log.warn("AI 熔断器 OPEN，立即降级 | provider={} | scenario={}", providerCode, scenario);
            throw new AiException(
                    "AI Provider " + providerCode + " 熔断中，请稍后重试",
                    providerCode,
                    scenario,
                    503,
                    true,
                    0L
            );
        }

        try {
            return cb.executeSupplier(supplier);
        } catch (io.github.resilience4j.circuitbreaker.CallNotPermittedException e) {
            log.warn("AI 熔断器拒绝调用 | provider={} | scenario={}", providerCode, scenario);
            throw new AiException(
                    "AI Provider " + providerCode + " 熔断拒绝，请稍后重试",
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
}
