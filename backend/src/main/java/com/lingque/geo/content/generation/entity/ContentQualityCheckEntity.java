package com.lingque.geo.content.generation.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("content_quality_check")
public class ContentQualityCheckEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;
    private Long articleId;
    private Long generationRecordId;

    private BigDecimal brandConsistencyScore;
    private BigDecimal keywordCoverageScore;
    private BigDecimal structureScore;
    private BigDecimal geoRelevanceScore;
    private BigDecimal riskScore;
    private BigDecimal overallScore;

    private String issuesJson;
    private String suggestionsJson;

    private LocalDateTime createdAt;

    @TableLogic
    private Integer deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }

    public Long getArticleId() { return articleId; }
    public void setArticleId(Long articleId) { this.articleId = articleId; }

    public Long getGenerationRecordId() { return generationRecordId; }
    public void setGenerationRecordId(Long generationRecordId) { this.generationRecordId = generationRecordId; }

    public BigDecimal getBrandConsistencyScore() { return brandConsistencyScore; }
    public void setBrandConsistencyScore(BigDecimal brandConsistencyScore) { this.brandConsistencyScore = brandConsistencyScore; }

    public BigDecimal getKeywordCoverageScore() { return keywordCoverageScore; }
    public void setKeywordCoverageScore(BigDecimal keywordCoverageScore) { this.keywordCoverageScore = keywordCoverageScore; }

    public BigDecimal getStructureScore() { return structureScore; }
    public void setStructureScore(BigDecimal structureScore) { this.structureScore = structureScore; }

    public BigDecimal getGeoRelevanceScore() { return geoRelevanceScore; }
    public void setGeoRelevanceScore(BigDecimal geoRelevanceScore) { this.geoRelevanceScore = geoRelevanceScore; }

    public BigDecimal getRiskScore() { return riskScore; }
    public void setRiskScore(BigDecimal riskScore) { this.riskScore = riskScore; }

    public BigDecimal getOverallScore() { return overallScore; }
    public void setOverallScore(BigDecimal overallScore) { this.overallScore = overallScore; }

    public String getIssuesJson() { return issuesJson; }
    public void setIssuesJson(String issuesJson) { this.issuesJson = issuesJson; }

    public String getSuggestionsJson() { return suggestionsJson; }
    public void setSuggestionsJson(String suggestionsJson) { this.suggestionsJson = suggestionsJson; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}
