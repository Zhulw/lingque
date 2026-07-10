package com.lingque.geo.content.generation.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;

public record ContentGenerationRequest(
        String provider,
        String scene,
        String contentType,
        String templateId,
        String sourceType,
        String sourceId,
        String brandProfileId,
        List<String> keywordIds,
        String manualTopic,

        @NotBlank(message = "创作要求不能为空")
        String prompt,

        List<String> targetKeywords,
        String targetAudience,
        Boolean forceKnowledgeItems,
        List<String> knowledgeItemIds,
        Map<String, Object> options
) {
}
