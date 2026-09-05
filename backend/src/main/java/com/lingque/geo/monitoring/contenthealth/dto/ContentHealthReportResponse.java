package com.lingque.geo.monitoring.contenthealth.dto;

import com.lingque.geo.monitoring.contenthealth.entity.ContentHealthAuditEntity;
import java.time.LocalDateTime;

public record ContentHealthReportResponse(
    Long id,
    String title,
    String sourceUrl,
    Long articleId,
    Integer totalScore,
    Integer structureScore,
    Integer authorityScore,
    Integer entityClarityScore,
    Integer qaMatchScore,
    Integer freshnessScore,
    String structureSuggestion,
    String authoritySuggestion,
    String entityClaritySuggestion,
    String qaMatchSuggestion,
    String freshnessSuggestion,
    String overallSuggestion,
    String status,
    LocalDateTime createdAt
) {
    public static ContentHealthReportResponse from(ContentHealthAuditEntity e) {
        return new ContentHealthReportResponse(
            e.getId(), e.getTitle(), e.getSourceUrl(), e.getArticleId(),
            e.getTotalScore(), e.getStructureScore(), e.getAuthorityScore(),
            e.getEntityClarityScore(), e.getQaMatchScore(), e.getFreshnessScore(),
            e.getStructureSuggestion(), e.getAuthoritySuggestion(),
            e.getEntityClaritySuggestion(), e.getQaMatchSuggestion(),
            e.getFreshnessSuggestion(), e.getOverallSuggestion(),
            e.getStatus(), e.getCreatedAt()
        );
    }
}
