package com.lingque.geo.keyword.dto;

import java.util.List;

public record IndustryTemplateDto(
    String code,
    String name,
    String icon,
    String description,
    List<IndustryKeywordItem> keywords,
    List<String> complianceGuidelines,
    List<String> modelPreferences
) {
    public record IndustryKeywordItem(
        String word,
        String category,
        String intentStage,
        String cluster,
        Integer intentScore,
        String targetPrompt
    ) {}
}
