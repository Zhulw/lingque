package com.lingque.geo.brandtruth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class BrandTruthScoreCalculatorTest {

    private final BrandTruthScoreCalculator calculator = new BrandTruthScoreCalculator();

    @Test
    void noClaimsMeansNoSyntheticScore() {
        var result = calculator.calculate(new BrandTruthScoreCalculator.Input(0, 0, 0, 0, 0, 0, 0));
        assertFalse(result.available());
        assertEquals(BigDecimal.ZERO, result.truthHealthScore());
    }

    @Test
    void calculatesTransparentBtpScore() {
        var result = calculator.calculate(new BrandTruthScoreCalculator.Input(10, 8, 1, 2, 7, 1, 1));
        assertTrue(result.available());
        assertEquals(new BigDecimal("78.5"), result.truthHealthScore());
        assertEquals("controlled", result.level());
        assertEquals(4, result.components().size());
    }
}
