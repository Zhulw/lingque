package com.lingque.geo.growth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class RecommendationPowerCalculatorTest {

    private final RecommendationPowerCalculator calculator = new RecommendationPowerCalculator();

    @Test
    void returnsUnavailableWithoutRealSamples() {
        var result = calculator.calculate(new RecommendationPowerCalculator.Input(
                0, new BigDecimal("90"), new BigDecimal("90"), new BigDecimal("90"),
                new BigDecimal("90"), new BigDecimal("90")));

        assertFalse(result.available());
        assertEquals(BigDecimal.ZERO, result.score());
        assertEquals("not_available", result.level());
        assertTrue(result.components().isEmpty());
    }

    @Test
    void calculatesWeightedRecommendationPowerFromEvidence() {
        var result = calculator.calculate(new RecommendationPowerCalculator.Input(
                48, new BigDecimal("80"), new BigDecimal("70"), new BigDecimal("60"),
                new BigDecimal("50"), new BigDecimal("90")));

        assertTrue(result.available());
        assertEquals(new BigDecimal("71.0"), result.score());
        assertEquals("growing", result.level());
        assertEquals(5, result.components().size());
        assertEquals(new BigDecimal("24.00"), result.components().getFirst().contribution());
    }

    @Test
    void clampsInputsToPreventInvalidScores() {
        var result = calculator.calculate(new RecommendationPowerCalculator.Input(
                1, new BigDecimal("160"), new BigDecimal("-20"), new BigDecimal("100"),
                new BigDecimal("100"), new BigDecimal("100")));

        assertEquals(new BigDecimal("80.0"), result.score());
        assertEquals("leading", result.level());
    }
}
