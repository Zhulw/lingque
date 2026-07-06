package com.lingque.geo.keyword.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@TableName("keyword")
public class KeywordEntity {
    @TableId(type = IdType.ASSIGN_ID)
    public Long id;

    public Long tenantId;

    public String word;

    public String category;

    public String status;

    public Long searchVolume;

    public BigDecimal competition;

    public BigDecimal trend;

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
    public String getWord() { return word; }
    public void setWord(String word) { this.word = word; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getSearchVolume() { return searchVolume; }
    public void setSearchVolume(Long searchVolume) { this.searchVolume = searchVolume; }
    public BigDecimal getCompetition() { return competition; }
    public void setCompetition(BigDecimal competition) { this.competition = competition; }
    public BigDecimal getTrend() { return trend; }
    public void setTrend(BigDecimal trend) { this.trend = trend; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
