package com.lingque.geo.ai.fallback;

import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * AI 降级策略注册表。
 */
@Component
public class AiFallbackRegistry {

    private final Map<AiScenario, AiFallbackStrategy> strategies = new ConcurrentHashMap<>();

    public void register(AiScenario scenario, AiFallbackStrategy strategy) {
        strategies.put(scenario, strategy);
    }

    public boolean supports(AiScenario scenario) {
        return scenario != null && strategies.containsKey(scenario);
    }

    public AiChatResponse fallback(AiScenario scenario, AiChatRequest request) {
        AiFallbackStrategy strategy = strategies.get(scenario);
        if (strategy == null) {
            return null;
        }
        return strategy.fallback(request);
    }
}
