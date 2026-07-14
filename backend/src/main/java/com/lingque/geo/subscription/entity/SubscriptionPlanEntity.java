package com.lingque.geo.subscription.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@TableName("subscription_plan")
public class SubscriptionPlanEntity {

    @TableId(type = IdType.ASSIGN_ID)
    public Long id;
    public String name;
    public String shortName;
    public String description;
    public BigDecimal price;
    public String billingCycle;
    public String status;
    public Long aiVisibilityCheckQuota;
    public Long articleGenerateQuota;
    public Long crawlerTaskQuota;
    public Long eeatAssessmentQuota;
    public Long contentOptimizerQuota;
    public Long brandKnowledgeAssetQuota;
    public Long mediaStorageQuotaMb;
    public Integer maxUsers;
    public Long apiRequestQuota;
    public Integer priority;
    public String features;
    @TableLogic
    public Integer deleted;
    @TableField(fill = FieldFill.INSERT)
    public OffsetDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    public OffsetDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getShortName() { return shortName; }
    public void setShortName(String shortName) { this.shortName = shortName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getBillingCycle() { return billingCycle; }
    public void setBillingCycle(String billingCycle) { this.billingCycle = billingCycle; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getAiVisibilityCheckQuota() { return aiVisibilityCheckQuota; }
    public void setAiVisibilityCheckQuota(Long aiVisibilityCheckQuota) { this.aiVisibilityCheckQuota = aiVisibilityCheckQuota; }
    public Long getArticleGenerateQuota() { return articleGenerateQuota; }
    public void setArticleGenerateQuota(Long articleGenerateQuota) { this.articleGenerateQuota = articleGenerateQuota; }
    public Long getCrawlerTaskQuota() { return crawlerTaskQuota; }
    public void setCrawlerTaskQuota(Long crawlerTaskQuota) { this.crawlerTaskQuota = crawlerTaskQuota; }
    public Long getEeatAssessmentQuota() { return eeatAssessmentQuota; }
    public void setEeatAssessmentQuota(Long eeatAssessmentQuota) { this.eeatAssessmentQuota = eeatAssessmentQuota; }
    public Long getContentOptimizerQuota() { return contentOptimizerQuota; }
    public void setContentOptimizerQuota(Long contentOptimizerQuota) { this.contentOptimizerQuota = contentOptimizerQuota; }
    public Long getBrandKnowledgeAssetQuota() { return brandKnowledgeAssetQuota; }
    public void setBrandKnowledgeAssetQuota(Long brandKnowledgeAssetQuota) { this.brandKnowledgeAssetQuota = brandKnowledgeAssetQuota; }
    public Long getMediaStorageQuotaMb() { return mediaStorageQuotaMb; }
    public void setMediaStorageQuotaMb(Long mediaStorageQuotaMb) { this.mediaStorageQuotaMb = mediaStorageQuotaMb; }
    public Integer getMaxUsers() { return maxUsers; }
    public void setMaxUsers(Integer maxUsers) { this.maxUsers = maxUsers; }
    public Long getApiRequestQuota() { return apiRequestQuota; }
    public void setApiRequestQuota(Long apiRequestQuota) { this.apiRequestQuota = apiRequestQuota; }
    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }
    public String getFeatures() { return features; }
    public void setFeatures(String features) { this.features = features; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
