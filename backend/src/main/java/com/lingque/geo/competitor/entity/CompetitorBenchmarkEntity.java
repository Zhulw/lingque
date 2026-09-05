package com.lingque.geo.competitor.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@TableName("competitor_benchmark")
public class CompetitorBenchmarkEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;
    private Long competitorId;
    private String snapshotDate;
    private BigDecimal visibilityScore;
    private BigDecimal brandMentionRate;
    private BigDecimal recommendRate;
    private BigDecimal firstPlaceRate;
    private Integer citationCount;
    private Integer sourceCount;

    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getCompetitorId() { return competitorId; }
    public void setCompetitorId(Long competitorId) { this.competitorId = competitorId; }
    public String getSnapshotDate() { return snapshotDate; }
    public void setSnapshotDate(String snapshotDate) { this.snapshotDate = snapshotDate; }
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
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
