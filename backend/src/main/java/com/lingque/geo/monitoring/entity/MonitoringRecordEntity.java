package com.lingque.geo.monitoring.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@TableName("monitoring_record")
public class MonitoringRecordEntity {
  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public Long tenantId;

  public String platform;

  public BigDecimal mentionRate;

  public BigDecimal recommendRate;

  public Integer totalMentions;

  public Integer positiveMentions;

  public Integer negativeMentions;

  public Integer neutralMentions;

  public OffsetDateTime recordedAt;

  @TableField(fill = FieldFill.INSERT)
  public OffsetDateTime createdAt;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }
  public Long getTenantId() { return tenantId; }
  public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
  public String getPlatform() { return platform; }
  public void setPlatform(String platform) { this.platform = platform; }
  public BigDecimal getMentionRate() { return mentionRate; }
  public void setMentionRate(BigDecimal mentionRate) { this.mentionRate = mentionRate; }
  public BigDecimal getRecommendRate() { return recommendRate; }
  public void setRecommendRate(BigDecimal recommendRate) { this.recommendRate = recommendRate; }
  public Integer getTotalMentions() { return totalMentions; }
  public void setTotalMentions(Integer totalMentions) { this.totalMentions = totalMentions; }
  public Integer getPositiveMentions() { return positiveMentions; }
  public void setPositiveMentions(Integer positiveMentions) { this.positiveMentions = positiveMentions; }
  public Integer getNegativeMentions() { return negativeMentions; }
  public void setNegativeMentions(Integer negativeMentions) { this.negativeMentions = negativeMentions; }
  public Integer getNeutralMentions() { return neutralMentions; }
  public void setNeutralMentions(Integer neutralMentions) { this.neutralMentions = neutralMentions; }
  public OffsetDateTime getRecordedAt() { return recordedAt; }
  public void setRecordedAt(OffsetDateTime recordedAt) { this.recordedAt = recordedAt; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
