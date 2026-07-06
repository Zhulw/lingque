package com.lingque.geo.content.generation.dto;

import java.util.List;
import java.util.Map;

public record ArticleQualityScoreResponse(
        String articleId,
        Integer brandConsistencyScore,
        Integer keywordCoverageScore,
        Integer structureScore,
        Integer geoRelevanceScore,
        Integer riskScore,
        Integer overallScore,
        List<String> issues,
        List<String> suggestions,
        Map<String, Object> details
) {
}
