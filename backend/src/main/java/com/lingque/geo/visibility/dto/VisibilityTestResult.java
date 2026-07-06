package com.lingque.geo.visibility.dto;

import java.time.LocalDateTime;
import java.util.List;

public record VisibilityTestResult(
        String brandName,
        String industry,
        String question,
        String provider,
        String model,
        String answer,
        boolean mentioned,
        boolean recommended,
        int mentionCount,
        Integer rankPosition,
        List<String> competitorsMentioned,
        int visibilityScore,
        String summary,
        LocalDateTime testedAt
) {
}
