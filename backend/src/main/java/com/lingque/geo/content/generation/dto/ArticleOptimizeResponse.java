package com.lingque.geo.content.generation.dto;

import java.util.List;
import java.util.Map;

public record ArticleOptimizeResponse(
        String articleId,
        String versionId,
        String title,
        String content,
        String summary,
        ContentScoreCardResponse beforeScore,
        ContentScoreCardResponse afterScore,
        List<String> appliedSuggestions,
        Map<String, Object> details
) {
}
