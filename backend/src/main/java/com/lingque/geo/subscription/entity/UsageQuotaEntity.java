package com.lingque.geo.subscription.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.OffsetDateTime;

@TableName("usage_quota")
public class UsageQuotaEntity {

    @TableId(type = IdType.ASSIGN_ID)
    public Long id;
    public Long tenantId;
    public String resourceType;
    public Long used;
    @TableField("quota_limit")
    public Long quotaLimit;
    public String resetPeriod;
    public OffsetDateTime lastResetAt;
    public OffsetDateTime nextResetAt;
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
    public String getResourceType() { return resourceType; }
    public void setResourceType(String resourceType) { this.resourceType = resourceType; }
    public Long getUsed() { return used; }
    public void setUsed(Long used) { this.used = used; }
    public Long getQuotaLimit() { return quotaLimit; }
    public void setQuotaLimit(Long quotaLimit) { this.quotaLimit = quotaLimit; }
    public String getResetPeriod() { return resetPeriod; }
    public void setResetPeriod(String resetPeriod) { this.resetPeriod = resetPeriod; }
    public OffsetDateTime getLastResetAt() { return lastResetAt; }
    public void setLastResetAt(OffsetDateTime lastResetAt) { this.lastResetAt = lastResetAt; }
    public OffsetDateTime getNextResetAt() { return nextResetAt; }
    public void setNextResetAt(OffsetDateTime nextResetAt) { this.nextResetAt = nextResetAt; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
