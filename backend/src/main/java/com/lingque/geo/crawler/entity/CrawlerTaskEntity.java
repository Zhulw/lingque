package com.lingque.geo.crawler.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@TableName("crawler_task")
public class CrawlerTaskEntity {

  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public Long tenantId;

  public Long userId;

  public String name;

  public String brandName;

  public String brandDomain;

  public String questionsJson;

  public String providersJson;

  public String status;

  public Integer totalQueries;

  public Integer indexedCount;

  public Integer notIndexedCount;

  public BigDecimal coverageRate;

  public String errorMessage;

  public Integer completedQueries;

  public Integer progress;

  public String progressStage;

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
  public String getBrandDomain() { return brandDomain; }
  public void setBrandDomain(String brandDomain) { this.brandDomain = brandDomain; }
  public String getQuestionsJson() { return questionsJson; }
  public void setQuestionsJson(String questionsJson) { this.questionsJson = questionsJson; }
  public String getProvidersJson() { return providersJson; }
  public void setProvidersJson(String providersJson) { this.providersJson = providersJson; }
  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }
  public Integer getTotalQueries() { return totalQueries; }
  public void setTotalQueries(Integer totalQueries) { this.totalQueries = totalQueries; }
  public Integer getIndexedCount() { return indexedCount; }
  public void setIndexedCount(Integer indexedCount) { this.indexedCount = indexedCount; }
  public Integer getNotIndexedCount() { return notIndexedCount; }
  public void setNotIndexedCount(Integer notIndexedCount) { this.notIndexedCount = notIndexedCount; }
  public BigDecimal getCoverageRate() { return coverageRate; }
  public void setCoverageRate(BigDecimal coverageRate) { this.coverageRate = coverageRate; }
  public String getErrorMessage() { return errorMessage; }
  public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
  public Integer getCompletedQueries() { return completedQueries; }
  public void setCompletedQueries(Integer completedQueries) { this.completedQueries = completedQueries; }
  public Integer getProgress() { return progress; }
  public void setProgress(Integer progress) { this.progress = progress; }
  public String getProgressStage() { return progressStage; }
  public void setProgressStage(String progressStage) { this.progressStage = progressStage; }
  public Integer getDeleted() { return deleted; }
  public void setDeleted(Integer deleted) { this.deleted = deleted; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
  public OffsetDateTime getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
