package com.lingque.geo.health.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.sql.Timestamp;

@TableName("geo_health_score")
public class GeoHealthScoreEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long tenantId;
    private Integer totalScore;
    private Integer knowledgeCompletenessScore;
    private Integer contentAiFriendlyScore;
    private Integer schemaCoverageScore;
    private Integer aiEngineVisibilityScore;
    private Integer knowledgeItemCount;
    private BigDecimal knowledgeCompletenessRate;
    private Integer contentHealthAvgScore;
    private Integer contentArticleCount;
    private Integer schemaTaggedCount;
    private Integer schemaTotalCount;
    private BigDecimal schemaCoverageRate;
    private Integer aiEngineCount;
    private BigDecimal aiVisibilityRate;
    private String evaluationNote;

    @TableField(fill = com.baomidou.mybatisplus.annotation.FieldFill.INSERT)
    private Timestamp createdAt;

    @TableField(fill = com.baomidou.mybatisplus.annotation.FieldFill.UPDATE)
    private Timestamp updatedAt;

    @TableLogic
    private Integer deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Integer getTotalScore() { return totalScore; }
    public void setTotalScore(Integer totalScore) { this.totalScore = totalScore; }
    public Integer getKnowledgeCompletenessScore() { return knowledgeCompletenessScore; }
    public void setKnowledgeCompletenessScore(Integer knowledgeCompletenessScore) { this.knowledgeCompletenessScore = knowledgeCompletenessScore; }
    public Integer getContentAiFriendlyScore() { return contentAiFriendlyScore; }
    public void setContentAiFriendlyScore(Integer contentAiFriendlyScore) { this.contentAiFriendlyScore = contentAiFriendlyScore; }
    public Integer getSchemaCoverageScore() { return schemaCoverageScore; }
    public void setSchemaCoverageScore(Integer schemaCoverageScore) { this.schemaCoverageScore = schemaCoverageScore; }
    public Integer getAiEngineVisibilityScore() { return aiEngineVisibilityScore; }
    public void setAiEngineVisibilityScore(Integer aiEngineVisibilityScore) { this.aiEngineVisibilityScore = aiEngineVisibilityScore; }
    public Integer getKnowledgeItemCount() { return knowledgeItemCount; }
    public void setKnowledgeItemCount(Integer knowledgeItemCount) { this.knowledgeItemCount = knowledgeItemCount; }
    public BigDecimal getKnowledgeCompletenessRate() { return knowledgeCompletenessRate; }
    public void setKnowledgeCompletenessRate(BigDecimal knowledgeCompletenessRate) { this.knowledgeCompletenessRate = knowledgeCompletenessRate; }
    public Integer getContentHealthAvgScore() { return contentHealthAvgScore; }
    public void setContentHealthAvgScore(Integer contentHealthAvgScore) { this.contentHealthAvgScore = contentHealthAvgScore; }
    public Integer getContentArticleCount() { return contentArticleCount; }
    public void setContentArticleCount(Integer contentArticleCount) { this.contentArticleCount = contentArticleCount; }
    public Integer getSchemaTaggedCount() { return schemaTaggedCount; }
    public void setSchemaTaggedCount(Integer schemaTaggedCount) { this.schemaTaggedCount = schemaTaggedCount; }
    public Integer getSchemaTotalCount() { return schemaTotalCount; }
    public void setSchemaTotalCount(Integer schemaTotalCount) { this.schemaTotalCount = schemaTotalCount; }
    public BigDecimal getSchemaCoverageRate() { return schemaCoverageRate; }
    public void setSchemaCoverageRate(BigDecimal schemaCoverageRate) { this.schemaCoverageRate = schemaCoverageRate; }
    public Integer getAiEngineCount() { return aiEngineCount; }
    public void setAiEngineCount(Integer aiEngineCount) { this.aiEngineCount = aiEngineCount; }
    public BigDecimal getAiVisibilityRate() { return aiVisibilityRate; }
    public void setAiVisibilityRate(BigDecimal aiVisibilityRate) { this.aiVisibilityRate = aiVisibilityRate; }
    public String getEvaluationNote() { return evaluationNote; }
    public void setEvaluationNote(String evaluationNote) { this.evaluationNote = evaluationNote; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}