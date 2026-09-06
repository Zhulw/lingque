package com.lingque.geo.knowledge.dto;

import java.math.BigDecimal;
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
            Long evidenceCount,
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


}
