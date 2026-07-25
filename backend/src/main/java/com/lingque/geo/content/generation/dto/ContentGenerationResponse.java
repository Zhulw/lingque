package com.lingque.geo.content.generation.dto;

import java.util.List;
import java.util.Map;

public record ContentGenerationResponse(
        String recordId,
        String provider,
        String model,
        String scene,
        String contentType,
        String title,
        String summary,
        String content,
        List<String> keywords,
        List<String> tags,
        List<Map<String, Object>> faq,
        String cta,
        Map<String, Object> quality,
        Long tokensUsed,
        Long durationMs,
        Map<String, Object> knowledgeUsage,
        String schemaJsonLd
) {
}
