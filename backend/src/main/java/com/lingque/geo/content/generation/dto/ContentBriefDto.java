package com.lingque.geo.content.generation.dto;

import java.util.List;

public record ContentBriefDto(
    String briefId,
    String targetKeyword,
    String intentStage,
    String suggestedTitle,
    String primaryAngle,
    List<String> competitorSuppressionPoints,
    List<String> recommendedHeadings,
    List<String> eeatEvidenceRequired,
    List<String> targetModelAdvice,
    String targetModel
) {}
