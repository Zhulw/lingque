package com.lingque.geo.knowledge.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class KnowledgeDtos {

    private KnowledgeDtos() {
    }

    public record BrandKnowledgeItemResponse(
            String id,
            String tenantId,
            String brandProfileId,
            String category,
            String title,
            String content,
            String sourceType,
            String sourceName,
            String sourceUrl,
            String tags,
            BigDecimal confidenceScore,
            String status,
            Integer sortOrder,
            Integer version,
            Long citationCount,
            String createdAt,
            String updatedAt
    ) {
    }

    public record BrandKnowledgeItemRequest(
            String brandProfileId,
            String category,
            String title,
            String content,
            String sourceType,
            String sourceName,
            String sourceUrl,
            String tags,
            BigDecimal confidenceScore,
            String status,
            Integer sortOrder
    ) {
    }

    public record BrandKnowledgeSummaryResponse(
            long total,
            long companyCount,
            long productCount,
            long caseCount,
            long proofCount,
            long faqCount,
            long termCount,
            int completeness,
            Map<String, Long> categoryCounts
    ) {
    }


    public record BrandKnowledgeAssetResponse(
            String id,
            String tenantId,
            String brandProfileId,
            String knowledgeItemId,
            String fileId,
            String assetType,
            String assetRole,
            String title,
            String description,
            Integer sortOrder,
            String fileName,
            String originalName,
            String fileUrl,
            Long fileSize,
            String fileType,
            String mimeType,
            String storageType,
            String thumbnailUrl,
            String thumbnailStatus,
            Integer thumbnailWidth,
            Integer thumbnailHeight,
            Long thumbnailSize,
            String createdAt,
            String updatedAt
    ) {
    }

    public record BrandKnowledgeAssetRequest(
            String brandProfileId,
            String knowledgeItemId,
            String fileId,
            String assetType,
            String assetRole,
            String title,
            String description,
            Integer sortOrder
    ) {
    }


    public record BrandKnowledgeAssetRelationRequest(
            String brandProfileId,
            String assetId,
            String knowledgeItemId,
            String relationType,
            Integer evidenceStrength,
            String quoteText,
            Integer pageNo,
            String remark
    ) {
    }

    public record BrandKnowledgeAssetRelationResponse(
            String id,
            String tenantId,
            String brandProfileId,
            String assetId,
            String knowledgeItemId,
            String relationType,
            Integer evidenceStrength,
            String quoteText,
            Integer pageNo,
            String remark,
            String assetTitle,
            String assetType,
            String fileName,
            String originalName,
            String fileUrl,
            Long fileSize,
            String fileType,
            String knowledgeTitle,
            String knowledgeCategory,
            String createdAt,
            String updatedAt
    ) {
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
