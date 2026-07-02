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
            BigDecimal confidenceScore,
            String status,
            Integer sortOrder,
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
            String itemType,
            String keywordType,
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
            String createdAt,
            String updatedAt
    ) {
    }

    public record KeywordQuestionItemRequest(
            String itemType,
            String keywordType,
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
            String sourceType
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
}
