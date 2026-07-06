package com.lingque.geo.knowledge.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class KnowledgeContextDtos {

    private KnowledgeContextDtos() {
    }

    public record KnowledgeContextResponse(
            String scene,
            String keyword,
            Integer limit,
            BrandProfileContext brandProfile,
            KnowledgeSummaryContext summary,
            List<KnowledgeItemContext> knowledgeItems,
            List<String> missingHints,
            List<String> usageGuidelines
    ) {
    }

    public record BrandProfileContext(
            String id,
            String brandName,
            String companyName,
            String website,
            String industry,
            String mainProducts,
            String targetCustomers,
            String coreAdvantages,
            String competitors,
            String brandTone,
            String forbiddenWords,
            String logoUrl
    ) {
    }

    public record KnowledgeSummaryContext(
            long total,
            Map<String, Long> categoryCounts,
            int completeness
    ) {
    }

    public record KnowledgeItemContext(
            String id,
            String category,
            String title,
            String content,
            String sourceType,
            String sourceName,
            BigDecimal confidenceScore,
            Integer sortOrder,
            List<EvidenceContext> evidences
    ) {
    }

    public record EvidenceContext(
            String id,
            String assetId,
            String fileId,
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
            String fileType
    ) {
    }
}
