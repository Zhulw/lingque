package com.lingque.geo.i18n.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("cross_border_run")
public class CrossBorderRunEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long tenantId;
    private Long localeId;
    private String locale;
    private String status;
    private BigDecimal visibilityScore;
    private BigDecimal brandMentionRate;
    private BigDecimal recommendRate;
    private Integer totalQueries;
    private Integer successQueries;
    private String aiSuggestion;
    private String resultJson;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    @TableLogic
    private Integer deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getLocaleId() { return localeId; }
    public void setLocaleId(Long localeId) { this.localeId = localeId; }
    public String getLocale() { return locale; }
    public void setLocale(String locale) { this.locale = locale; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public BigDecimal getVisibilityScore() { return visibilityScore; }
    public void setVisibilityScore(BigDecimal visibilityScore) { this.visibilityScore = visibilityScore; }
    public BigDecimal getBrandMentionRate() { return brandMentionRate; }
    public void setBrandMentionRate(BigDecimal brandMentionRate) { this.brandMentionRate = brandMentionRate; }
    public BigDecimal getRecommendRate() { return recommendRate; }
    public void setRecommendRate(BigDecimal recommendRate) { this.recommendRate = recommendRate; }
    public Integer getTotalQueries() { return totalQueries; }
    public void setTotalQueries(Integer totalQueries) { this.totalQueries = totalQueries; }
    public Integer getSuccessQueries() { return successQueries; }
    public void setSuccessQueries(Integer successQueries) { this.successQueries = successQueries; }
    public String getAiSuggestion() { return aiSuggestion; }
    public void setAiSuggestion(String aiSuggestion) { this.aiSuggestion = aiSuggestion; }
    public String getResultJson() { return resultJson; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}
