package com.lingque.geo.eeat.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@TableName("eeat_assessment")
public class EeatAssessmentEntity {

  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public Long tenantId;

  public Long userId;

  public String name;

  public String brandName;

  public String websiteUrl;

  public String industry;

  public String contentSummary;

  public String status;

  public BigDecimal overallScore;

  public BigDecimal experienceScore;

  public BigDecimal expertiseScore;

  public BigDecimal authorityScore;

  public BigDecimal trustScore;

  public String dimensionDetails;

  public Integer suggestionCount;

  public Integer highPriorityCount;

  public String errorMessage;

  @TableLogic
  public Integer deleted;

  @TableField(fill = FieldFill.INSERT)
  public OffsetDateTime createdAt;

  @TableField(fill = FieldFill.INSERT_UPDATE)
  public OffsetDateTime updatedAt;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }
  public Long getTenantId() { return tenantId; }
  public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
  public Long getUserId() { return userId; }
  public void setUserId(Long userId) { this.userId = userId; }
  public String getName() { return name; }
  public void setName(String name) { this.name = name; }
  public String getBrandName() { return brandName; }
  public void setBrandName(String brandName) { this.brandName = brandName; }
  public String getWebsiteUrl() { return websiteUrl; }
  public void setWebsiteUrl(String websiteUrl) { this.websiteUrl = websiteUrl; }
  public String getIndustry() { return industry; }
  public void setIndustry(String industry) { this.industry = industry; }
  public String getContentSummary() { return contentSummary; }
  public void setContentSummary(String contentSummary) { this.contentSummary = contentSummary; }
  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }
  public BigDecimal getOverallScore() { return overallScore; }
  public void setOverallScore(BigDecimal overallScore) { this.overallScore = overallScore; }
  public BigDecimal getExperienceScore() { return experienceScore; }
  public void setExperienceScore(BigDecimal experienceScore) { this.experienceScore = experienceScore; }
  public BigDecimal getExpertiseScore() { return expertiseScore; }
  public void setExpertiseScore(BigDecimal expertiseScore) { this.expertiseScore = expertiseScore; }
  public BigDecimal getAuthorityScore() { return authorityScore; }
  public void setAuthorityScore(BigDecimal authorityScore) { this.authorityScore = authorityScore; }
  public BigDecimal getTrustScore() { return trustScore; }
  public void setTrustScore(BigDecimal trustScore) { this.trustScore = trustScore; }
  public String getDimensionDetails() { return dimensionDetails; }
  public void setDimensionDetails(String dimensionDetails) { this.dimensionDetails = dimensionDetails; }
  public Integer getSuggestionCount() { return suggestionCount; }
  public void setSuggestionCount(Integer suggestionCount) { this.suggestionCount = suggestionCount; }
  public Integer getHighPriorityCount() { return highPriorityCount; }
  public void setHighPriorityCount(Integer highPriorityCount) { this.highPriorityCount = highPriorityCount; }
  public String getErrorMessage() { return errorMessage; }
  public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
  public Integer getDeleted() { return deleted; }
  public void setDeleted(Integer deleted) { this.deleted = deleted; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
  public OffsetDateTime getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
