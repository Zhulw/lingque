package com.lingque.geo.monitoring.contenthealth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("content_health_audit")
public class ContentHealthAuditEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long tenantId;
    private String title;
    private String sourceUrl;
    private Long articleId;
    private String content;
    private Integer totalScore;
    private Integer structureScore;
    private Integer authorityScore;
    private Integer entityClarityScore;
    private Integer qaMatchScore;
    private Integer freshnessScore;
    private String structureSuggestion;
    private String authoritySuggestion;
    private String entityClaritySuggestion;
    private String qaMatchSuggestion;
    private String freshnessSuggestion;
    private String overallSuggestion;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public Long getArticleId() { return articleId; }
    public void setArticleId(Long articleId) { this.articleId = articleId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Integer getTotalScore() { return totalScore; }
    public void setTotalScore(Integer totalScore) { this.totalScore = totalScore; }
    public Integer getStructureScore() { return structureScore; }
    public void setStructureScore(Integer structureScore) { this.structureScore = structureScore; }
    public Integer getAuthorityScore() { return authorityScore; }
    public void setAuthorityScore(Integer authorityScore) { this.authorityScore = authorityScore; }
    public Integer getEntityClarityScore() { return entityClarityScore; }
    public void setEntityClarityScore(Integer entityClarityScore) { this.entityClarityScore = entityClarityScore; }
    public Integer getQaMatchScore() { return qaMatchScore; }
    public void setQaMatchScore(Integer qaMatchScore) { this.qaMatchScore = qaMatchScore; }
    public Integer getFreshnessScore() { return freshnessScore; }
    public void setFreshnessScore(Integer freshnessScore) { this.freshnessScore = freshnessScore; }
    public String getStructureSuggestion() { return structureSuggestion; }
    public void setStructureSuggestion(String structureSuggestion) { this.structureSuggestion = structureSuggestion; }
    public String getAuthoritySuggestion() { return authoritySuggestion; }
    public void setAuthoritySuggestion(String authoritySuggestion) { this.authoritySuggestion = authoritySuggestion; }
    public String getEntityClaritySuggestion() { return entityClaritySuggestion; }
    public void setEntityClaritySuggestion(String entityClaritySuggestion) { this.entityClaritySuggestion = entityClaritySuggestion; }
    public String getQaMatchSuggestion() { return qaMatchSuggestion; }
    public void setQaMatchSuggestion(String qaMatchSuggestion) { this.qaMatchSuggestion = qaMatchSuggestion; }
    public String getFreshnessSuggestion() { return freshnessSuggestion; }
    public void setFreshnessSuggestion(String freshnessSuggestion) { this.freshnessSuggestion = freshnessSuggestion; }
    public String getOverallSuggestion() { return overallSuggestion; }
    public void setOverallSuggestion(String overallSuggestion) { this.overallSuggestion = overallSuggestion; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}
