package com.lingque.geo.keyword.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * DTOs for the keyword/question library backed by keyword_question_item.
 *
 * <p>The DTO belongs to the keyword domain and is shared by content generation,
 * monitoring and the keyword workspace.</p>
 */
public final class KeywordQuestionDtos {

    private KeywordQuestionDtos() {
    }

    public record KeywordQuestionItemResponse(
            String id,
            String tenantId,
            String brandProfileId,
            String itemType,
            String keywordType,
            String questionType,
            String text,
            String normalizedText,
            String intent,
            String clusterName,
            String scenario,
            Integer priority,
            Long searchVolume,
            BigDecimal competition,
            BigDecimal trend,
            String status,
            String sourceType,
            Boolean useForGeneration,
            Boolean useForDiagnosis,
            Boolean useForRecheck,
            Boolean expectBrandMention,
            String sourceTemplateId,
            String remark,
            String createdAt,
            String updatedAt
    ) {
    }

    public record KeywordQuestionItemRequest(
            String brandProfileId,
            String itemType,
            String keywordType,
            String questionType,
            String text,
            String normalizedText,
            String intent,
            String clusterName,
            String scenario,
            Integer priority,
            Long searchVolume,
            BigDecimal competition,
            BigDecimal trend,
            String status,
            String sourceType,
            Boolean useForGeneration,
            Boolean useForDiagnosis,
            Boolean useForRecheck,
            Boolean expectBrandMention,
            String sourceTemplateId,
            String remark
    ) {
    }

    public record KeywordQuestionSummaryResponse(
            long total,
            long coreCount,
            long longTailCount,
            long questionCount,
            long clusterCount,
            Map<String, Long> typeCounts,
            List<String> topClusters
    ) {
    }

    public record KeywordQuestionCsvImportResponse(
            int totalRows,
            int importedCount,
            int skippedDuplicateCount
    ) {
    }

    public record KeywordExpandRequest(
            List<String> seedKeywords,
            Integer count,
            String tone
    ) {
    }

    public record KeywordExpandCandidate(
            String text,
            String itemType,
            String keywordType,
            String intent,
            String clusterName,
            String scenario,
            Integer priority
    ) {
    }
}
