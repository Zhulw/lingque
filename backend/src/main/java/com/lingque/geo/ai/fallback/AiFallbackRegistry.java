package com.lingque.geo.ai.fallback;

import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * AI 降级策略注册表。
 */
@Component
public class AiFallbackRegistry {

    private static final Set<AiScenario> REAL_RESULT_REQUIRED = EnumSet.of(
            AiScenario.VISIBILITY,
            AiScenario.CRAWLER,
            AiScenario.RECHECK,
            AiScenario.WEB_CRAWL
    );

    private final Map<AiScenario, AiFallbackStrategy> strategies = new ConcurrentHashMap<>();

    public void register(AiScenario scenario, AiFallbackStrategy strategy) {
        if (REAL_RESULT_REQUIRED.contains(scenario)) {
            return;
        }
        strategies.put(scenario, strategy);
    }

    public boolean supports(AiScenario scenario) {
        return scenario != null
                && !REAL_RESULT_REQUIRED.contains(scenario)
                && strategies.containsKey(scenario);
    }

    public AiChatResponse fallback(AiScenario scenario, AiChatRequest request) {
        AiFallbackStrategy strategy = strategies.get(scenario);
        if (strategy == null) {
            return null;
        }
        return strategy.fallback(request);
    }
}
