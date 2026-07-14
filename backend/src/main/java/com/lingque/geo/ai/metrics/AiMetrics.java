package com.lingque.geo.ai.metrics;

import com.lingque.geo.ai.model.AiScenario;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.Timer;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

/**
 * AI 调用 Micrometer 指标。
 *
 * <p>暴露以下指标：
 * <ul>
 *   <li>{@code ai.calls.total} - 调用次数（tags: provider, model, scenario, status）</li>
 *   <li>{@code ai.calls.duration} - 调用耗时（tags: provider, model, scenario）</li>
 *   <li>{@code ai.tokens.total} - token 消耗（tags: provider, model, type=prompt|completion）</li>
 * </ul>
 */
@Component
public class AiMetrics {

    private static final String CALLS_TOTAL = "ai.calls.total";
    private static final String CALLS_DURATION = "ai.calls.duration";
    private static final String TOKENS_TOTAL = "ai.tokens.total";

    private final MeterRegistry meterRegistry;

    public AiMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    /**
     * 记录一次 AI 调用。
     *
     * @param provider  厂商代码
     * @param model     模型名称
     * @param scenario  调用场景
     * @param status    状态：SUCCESS / FALLBACK / FAILED
     * @param durationMs 耗时（毫秒）
     */
    public void recordCall(String provider, String model, AiScenario scenario, String status, long durationMs) {
        Tags baseTags = Tags.of(
                "provider", provider == null ? "unknown" : provider,
                "model", model == null ? "unknown" : model,
                "scenario", scenario == null ? "unknown" : scenario.name()
        );
        Counter.builder(CALLS_TOTAL)
                .tags(baseTags.and("status", status == null ? "unknown" : status))
                .description("AI 调用总次数")
                .register(meterRegistry)
                .increment();
        Timer.builder(CALLS_DURATION)
                .tags(baseTags)
                .description("AI 调用耗时")
                .register(meterRegistry)
                .record(durationMs, TimeUnit.MILLISECONDS);
    }

    /**
     * 记录 token 消耗。
     */
    public void recordTokens(String provider, String model, String type, int tokens) {
        if (tokens <= 0) {
            return;
        }
        Tags tags = Tags.of(
                "provider", provider == null ? "unknown" : provider,
                "model", model == null ? "unknown" : model,
                "type", type == null ? "unknown" : type
        );
        Counter.builder(TOKENS_TOTAL)
                .tags(tags)
                .description("AI token 消耗总数")
                .register(meterRegistry)
                .increment(tokens);
    }
}
