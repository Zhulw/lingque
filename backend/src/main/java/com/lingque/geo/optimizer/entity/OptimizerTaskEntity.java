package com.lingque.geo.optimizer.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@TableName("optimizer_task")
public class OptimizerTaskEntity {

  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public Long tenantId;

  public Long userId;

  public String name;

  public String brandName;

  public String industry;

  public String targetKeywords;

  public String status;

  public BigDecimal overallScore;

  public Integer suggestionCount;

  public Integer highPriorityCount;

  public Long visibilityRunId;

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
  public String getIndustry() { return industry; }
  public void setIndustry(String industry) { this.industry = industry; }
  public String getTargetKeywords() { return targetKeywords; }
  public void setTargetKeywords(String targetKeywords) { this.targetKeywords = targetKeywords; }
  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }
  public BigDecimal getOverallScore() { return overallScore; }
  public void setOverallScore(BigDecimal overallScore) { this.overallScore = overallScore; }
  public Integer getSuggestionCount() { return suggestionCount; }
  public void setSuggestionCount(Integer suggestionCount) { this.suggestionCount = suggestionCount; }
  public Integer getHighPriorityCount() { return highPriorityCount; }
  public void setHighPriorityCount(Integer highPriorityCount) { this.highPriorityCount = highPriorityCount; }
  public Long getVisibilityRunId() { return visibilityRunId; }
  public void setVisibilityRunId(Long visibilityRunId) { this.visibilityRunId = visibilityRunId; }
  public String getErrorMessage() { return errorMessage; }
  public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
  public Integer getDeleted() { return deleted; }
  public void setDeleted(Integer deleted) { this.deleted = deleted; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
  public OffsetDateTime getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
