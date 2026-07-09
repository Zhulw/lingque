package com.lingque.geo.ai.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.lingque.geo.ai.model.AiScenario;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class AiProviderPropertiesTest {

    @Test
    void shouldReturnDefaultConfigWhenScenarioNotConfigured() {
        AiProviderProperties.ProviderConfig config = new AiProviderProperties.ProviderConfig();
        config.setBaseUrl("https://api.deepseek.com");
        config.setApiKey("key");
        config.setModel("deepseek-chat");
        config.setMaxRetries(2);

        AiProviderProperties.ProviderConfig effective = config.effective(AiScenario.VISIBILITY);

        assertEquals("deepseek-chat", effective.getModel());
        assertEquals(2, effective.getMaxRetries());
    }

    @Test
    void shouldOverrideByScenario() {
        AiProviderProperties.ProviderConfig config = new AiProviderProperties.ProviderConfig();
        config.setBaseUrl("https://api.deepseek.com");
        config.setApiKey("key");
        config.setModel("deepseek-chat");
        config.setMaxRetries(2);
        config.setCostPer1kPrompt(BigDecimal.ONE);

        AiProviderProperties.ScenarioConfig scenario = new AiProviderProperties.ScenarioConfig();
        scenario.setModel("deepseek-reasoner");
        scenario.setMaxRetries(5);
        config.getScenarios().put(AiScenario.VISIBILITY, scenario);

        AiProviderProperties.ProviderConfig effective = config.effective(AiScenario.VISIBILITY);

        assertEquals("deepseek-reasoner", effective.getModel());
        assertEquals(5, effective.getMaxRetries());
        assertEquals(BigDecimal.ONE, effective.getCostPer1kPrompt());
    }
}
