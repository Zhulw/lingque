package com.lingque.geo.ai.usage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.lingque.geo.ai.config.AiProviderConfig;
import com.lingque.geo.ai.model.AiScenario;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class AiCostCalculatorTest {

    private final AiCostCalculator calculator = new AiCostCalculator();

    @Test
    void shouldReturnZeroWhenConfigIsNull() {
        assertEquals(0, calculator.estimate(null, 1000, 500).compareTo(BigDecimal.ZERO));
    }

    @Test
    void shouldReturnZeroWhenNoTokens() {
        AiProviderConfig config = new AiProviderConfig(
                "deepseek", "https://api.deepseek.com", "key", "model",
                60, 2, null, 1,
                new BigDecimal("0.001"), new BigDecimal("0.002"),
                AiScenario.VISIBILITY, null, AiProviderConfig.KeySource.PERSONAL);
        assertEquals(0, calculator.estimate(config, 0, 0).compareTo(BigDecimal.ZERO));
    }

    @Test
    void shouldCalculateCostBy1kTokens() {
        AiProviderConfig config = new AiProviderConfig(
                "deepseek", "https://api.deepseek.com", "key", "model",
                60, 2, null, 1,
                new BigDecimal("1.000000"), new BigDecimal("2.000000"),
                AiScenario.VISIBILITY, null, AiProviderConfig.KeySource.PERSONAL);
        BigDecimal cost = calculator.estimate(config, 1000, 500);
        assertEquals(new BigDecimal("2.0000000000"), cost);
    }
}
