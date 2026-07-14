package com.lingque.geo.competitor.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@TableName("competitor_benchmark")
public class CompetitorBenchmarkEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long tenantId;
    private Long competitorId;
    private LocalDate snapshotDate;
    private BigDecimal visibilityScore;
    private BigDecimal brandMentionRate;
    private BigDecimal recommendRate;
    private BigDecimal firstPlaceRate;
    private Integer citationCount;
    private Integer sourceCount;
    private String topTopicsJson;
    private LocalDateTime createdAt;
    @TableLogic
    private Integer deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getCompetitorId() { return competitorId; }
    public void setCompetitorId(Long competitorId) { this.competitorId = competitorId; }
    public LocalDate getSnapshotDate() { return snapshotDate; }
    public void setSnapshotDate(LocalDate snapshotDate) { this.snapshotDate = snapshotDate; }
    public BigDecimal getVisibilityScore() { return visibilityScore; }
    public void setVisibilityScore(BigDecimal visibilityScore) { this.visibilityScore = visibilityScore; }
    public BigDecimal getBrandMentionRate() { return brandMentionRate; }
    public void setBrandMentionRate(BigDecimal brandMentionRate) { this.brandMentionRate = brandMentionRate; }
    public BigDecimal getRecommendRate() { return recommendRate; }
    public void setRecommendRate(BigDecimal recommendRate) { this.recommendRate = recommendRate; }
    public BigDecimal getFirstPlaceRate() { return firstPlaceRate; }
    public void setFirstPlaceRate(BigDecimal firstPlaceRate) { this.firstPlaceRate = firstPlaceRate; }
    public Integer getCitationCount() { return citationCount; }
    public void setCitationCount(Integer citationCount) { this.citationCount = citationCount; }
    public Integer getSourceCount() { return sourceCount; }
    public void setSourceCount(Integer sourceCount) { this.sourceCount = sourceCount; }
    public String getTopTopicsJson() { return topTopicsJson; }
    public void setTopTopicsJson(String topTopicsJson) { this.topTopicsJson = topTopicsJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}
