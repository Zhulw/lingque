package com.lingque.geo.ai.fallback;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import org.junit.jupiter.api.Test;

class AiFallbackRegistryTest {

    @Test
    void rejectsFallbackStrategiesForMeasuredBusinessResults() {
        AiFallbackRegistry registry = new AiFallbackRegistry();
        AiFallbackStrategy strategy = request -> AiChatResponse.fallback("local", "mock");

        registry.register(AiScenario.VISIBILITY, strategy);
        registry.register(AiScenario.CRAWLER, strategy);
        registry.register(AiScenario.RECHECK, strategy);
        registry.register(AiScenario.WEB_CRAWL, strategy);
        registry.register(AiScenario.CONTENT_GENERATION, strategy);
        registry.register(AiScenario.GEO_WORKBENCH, strategy);

        assertFalse(registry.supports(AiScenario.VISIBILITY));
        assertFalse(registry.supports(AiScenario.CRAWLER));
        assertFalse(registry.supports(AiScenario.RECHECK));
        assertFalse(registry.supports(AiScenario.WEB_CRAWL));
        assertFalse(registry.supports(AiScenario.CONTENT_GENERATION));
        assertFalse(registry.supports(AiScenario.GEO_WORKBENCH));
    }

    @Test
    void keepsExplicitFallbackForNonScoringAssistantScenario() {
        AiFallbackRegistry registry = new AiFallbackRegistry();
        registry.register(AiScenario.ASSISTANT, request -> AiChatResponse.fallback("local", "help"));

        assertTrue(registry.supports(AiScenario.ASSISTANT));
    }
}
