package com.lingque.geo.keyword.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * DTOs for the keyword/question library backed by keyword_question_item.
 *
 * <p>This model is intentionally separate from the legacy keyword table model.
 * The two stores serve different workflows and can now be consolidated without
 * coupling them to the enterprise knowledge-base API.</p>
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

    public record KeywordTemplateIndustryResponse(
            String industryCode,
            String industryName,
            String subIndustryCode,
            String subIndustryName,
            String targetAudience,
            long templateCount
    ) {
    }

    public record KeywordQuestionTemplateResponse(
            String id,
            String industryCode,
            String industryName,
            String subIndustryCode,
            String subIndustryName,
            String targetAudience,
            String itemType,
            String text,
            String keywordType,
            String questionType,
            String intent,
            String scenario,
            String clusterName,
            Integer priority,
            Boolean useForGeneration,
            Boolean useForDiagnosis,
            Boolean useForRecheck,
            Boolean expectBrandMention,
            String status,
            Integer sortOrder,
            String remark
    ) {
    }

    public record KeywordOnboardingStateResponse(
            String id,
            String tenantId,
            String brandProfileId,
            String status,
            String selectedIndustryCode,
            String selectedSubIndustryCode,
            String selectedAudience,
            Integer importedCount,
            Boolean shouldShowGuide,
            Long activeItemCount,
            String dismissedAt,
            String completedAt,
            String createdAt,
            String updatedAt
    ) {
    }

    public record KeywordTemplateImportRequest(
            String brandProfileId,
            List<String> templateIds,
            String industryCode,
            String subIndustryCode,
            String targetAudience,
            Boolean useForGeneration,
            Boolean useForDiagnosis,
            Boolean useForRecheck,
            Boolean expectBrandMention
    ) {
    }

    public record KeywordTemplateImportResponse(
            int totalSelected,
            int importedCount,
            int skippedDuplicateCount,
            String onboardingStatus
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
