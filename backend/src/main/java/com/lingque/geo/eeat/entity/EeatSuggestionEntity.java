package com.lingque.geo.eeat.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@TableName("eeat_suggestion")
public class EeatSuggestionEntity {

  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public Long tenantId;

  public Long assessmentId;

  public String dimension;

  public String priority;

  public String title;

  public String description;

  public String action;

  public BigDecimal impactScore;

  public String status;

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
  public Long getAssessmentId() { return assessmentId; }
  public void setAssessmentId(Long assessmentId) { this.assessmentId = assessmentId; }
  public String getDimension() { return dimension; }
  public void setDimension(String dimension) { this.dimension = dimension; }
  public String getPriority() { return priority; }
  public void setPriority(String priority) { this.priority = priority; }
  public String getTitle() { return title; }
  public void setTitle(String title) { this.title = title; }
  public String getDescription() { return description; }
  public void setDescription(String description) { this.description = description; }
  public String getAction() { return action; }
  public void setAction(String action) { this.action = action; }
  public BigDecimal getImpactScore() { return impactScore; }
  public void setImpactScore(BigDecimal impactScore) { this.impactScore = impactScore; }
  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }
  public Integer getDeleted() { return deleted; }
  public void setDeleted(Integer deleted) { this.deleted = deleted; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
  public OffsetDateTime getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
