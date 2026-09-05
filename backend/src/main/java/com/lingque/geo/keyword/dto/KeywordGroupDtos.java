package com.lingque.geo.keyword.dto;

import java.util.List;
import java.util.Map;

public final class KeywordGroupDtos {

    private KeywordGroupDtos() {
    }

    public record KeywordGroupRequest(
            String name,
            String businessType,
            String coreBusiness,
            String description,
            String status,
            Map<String, List<String>> terms,
            List<String> combinationRules
    ) {
    }

    public record KeywordGroupSummaryResponse(
            String id,
            String name,
            String businessType,
            String coreBusiness,
            String status,
            int termCount,
            long keywordCount,
            long questionCount,
            String createdAt,
            String updatedAt
    ) {
    }

    public record KeywordGroupDetailResponse(
            String id,
            String name,
            String businessType,
            String coreBusiness,
            String description,
            String status,
            Map<String, List<String>> terms,
            List<String> combinationRules,
            List<String> keywordPreview,
            List<String> questionPreview,
            long keywordCount,
            long questionCount,
            String createdAt,
            String updatedAt
    ) {
    }

    public record KeywordGroupPreviewRequest(
            Map<String, List<String>> terms,
            List<String> combinationRules,
            Integer limit
    ) {
    }

    public record KeywordGroupPreviewResponse(
            List<String> keywords,
            List<String> questions,
            long keywordCount,
            long questionCount,
            boolean truncated
    ) {
    }
}
