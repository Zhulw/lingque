package com.lingque.geo.visibility.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("visibility_run")
public class VisibilityRun {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;

    private Long userId;

    private String name;

    private String brandName;

    private Long brandId;

    private String brandAliasesJson;

    private String brandDomain;

    private String industry;

    private String targetCustomer;

    private String keywordsJson;

    private String providersJson;

    private String competitorsJson;

    private String region;

    private String status;

    private Integer totalJobs;

    private Integer completedJobs;

    private Integer failedJobs;

    private BigDecimal brandMentionRate;

    private BigDecimal recommendRate;

    private BigDecimal firstPlaceRate;

    private BigDecimal competitorPressureRate;

    private BigDecimal sourceCoverageRate;

    private BigDecimal modelCoverageRate;

    private BigDecimal visibilityScore;

    private String topCompetitor;

    private String errorMessage;

    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBrandName() {
        return brandName;
    }

    public void setBrandName(String brandName) {
        this.brandName = brandName;
    }

    public Long getBrandId() {
        return brandId;
    }

    public void setBrandId(Long brandId) {
        this.brandId = brandId;
    }

    public String getBrandAliasesJson() {
        return brandAliasesJson;
    }

    public void setBrandAliasesJson(String brandAliasesJson) {
        this.brandAliasesJson = brandAliasesJson;
    }

    public String getBrandDomain() {
        return brandDomain;
    }

    public void setBrandDomain(String brandDomain) {
        this.brandDomain = brandDomain;
    }

    public String getIndustry() {
        return industry;
    }

    public void setIndustry(String industry) {
        this.industry = industry;
    }

    public String getTargetCustomer() {
        return targetCustomer;
    }

    public void setTargetCustomer(String targetCustomer) {
        this.targetCustomer = targetCustomer;
    }

    public String getKeywordsJson() {
        return keywordsJson;
    }

    public void setKeywordsJson(String keywordsJson) {
        this.keywordsJson = keywordsJson;
    }

    public String getProvidersJson() {
        return providersJson;
    }

    public void setProvidersJson(String providersJson) {
        this.providersJson = providersJson;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getTotalJobs() {
        return totalJobs;
    }

    public void setTotalJobs(Integer totalJobs) {
        this.totalJobs = totalJobs;
    }

    public Integer getCompletedJobs() {
        return completedJobs;
    }

    public void setCompletedJobs(Integer completedJobs) {
        this.completedJobs = completedJobs;
    }

    public Integer getFailedJobs() {
        return failedJobs;
    }

    public void setFailedJobs(Integer failedJobs) {
        this.failedJobs = failedJobs;
    }

    public BigDecimal getBrandMentionRate() {
        return brandMentionRate;
    }

    public void setBrandMentionRate(BigDecimal brandMentionRate) {
        this.brandMentionRate = brandMentionRate;
    }

    public BigDecimal getRecommendRate() {
        return recommendRate;
    }

    public void setRecommendRate(BigDecimal recommendRate) {
        this.recommendRate = recommendRate;
    }

    public BigDecimal getFirstPlaceRate() {
        return firstPlaceRate;
    }

    public void setFirstPlaceRate(BigDecimal firstPlaceRate) {
        this.firstPlaceRate = firstPlaceRate;
    }

    public BigDecimal getCompetitorPressureRate() {
        return competitorPressureRate;
    }

    public void setCompetitorPressureRate(BigDecimal competitorPressureRate) {
        this.competitorPressureRate = competitorPressureRate;
    }

    public BigDecimal getSourceCoverageRate() {
        return sourceCoverageRate;
    }

    public void setSourceCoverageRate(BigDecimal sourceCoverageRate) {
        this.sourceCoverageRate = sourceCoverageRate;
    }

    public BigDecimal getModelCoverageRate() {
        return modelCoverageRate;
    }

    public void setModelCoverageRate(BigDecimal modelCoverageRate) {
        this.modelCoverageRate = modelCoverageRate;
    }

    public BigDecimal getVisibilityScore() {
        return visibilityScore;
    }

    public void setVisibilityScore(BigDecimal visibilityScore) {
        this.visibilityScore = visibilityScore;
    }

    public String getTopCompetitor() {
        return topCompetitor;
    }

    public void setTopCompetitor(String topCompetitor) {
        this.topCompetitor = topCompetitor;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }


    public String getCompetitorsJson() {
        return competitorsJson;
    }

    public void setCompetitorsJson(String competitorsJson) {
        this.competitorsJson = competitorsJson;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

}
