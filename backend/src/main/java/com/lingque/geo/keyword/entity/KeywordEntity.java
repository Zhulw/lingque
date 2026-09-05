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

    /**
     * 意图阶段：AWARENESS(认知), CONSIDERATION(对比), DECISION(决策), PURCHASE(采购)
     */
    public String intentStage;

    /**
     * 主题聚类簇（如：核心优势、竞品对比、技术参数、解决方案、客户案例、定价策略）
     */
    public String cluster;

    /**
     * 意图强度打分 (1-100)
     */
    public Integer intentScore;

    /**
     * 大模型典型触发 Prompt / 提问范例
     */
    public String targetPrompt;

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
    public String getIntentStage() { return intentStage; }
    public void setIntentStage(String intentStage) { this.intentStage = intentStage; }
    public String getCluster() { return cluster; }
    public void setCluster(String cluster) { this.cluster = cluster; }
    public Integer getIntentScore() { return intentScore; }
    public void setIntentScore(Integer intentScore) { this.intentScore = intentScore; }
    public String getTargetPrompt() { return targetPrompt; }
    public void setTargetPrompt(String targetPrompt) { this.targetPrompt = targetPrompt; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
