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
            AiScenario.WEB_CRAWL,
            // 内容工坊的文章、GEO 诊断与结构增强会影响客户发布决策，
            // 没有真实模型结果时不能用示例分数或模板冒充真实结果。
            AiScenario.CONTENT_GENERATION,
            AiScenario.GEO_WORKBENCH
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
