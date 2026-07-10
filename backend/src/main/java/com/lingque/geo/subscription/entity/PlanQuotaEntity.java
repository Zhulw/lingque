package com.lingque.geo.subscription.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.OffsetDateTime;

@TableName("plan_quota")
public class PlanQuotaEntity {

    @TableId(type = IdType.ASSIGN_ID)
    public Long id;

    public Long planId;

    public String resourceType;

    @TableField("quota_limit")
    public Long quotaLimit;

    public String resetPeriod;

    @TableLogic
    public Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    public OffsetDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    public OffsetDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }
    public String getResourceType() { return resourceType; }
    public void setResourceType(String resourceType) { this.resourceType = resourceType; }
    public Long getQuotaLimit() { return quotaLimit; }
    public void setQuotaLimit(Long quotaLimit) { this.quotaLimit = quotaLimit; }
    public String getResetPeriod() { return resetPeriod; }
    public void setResetPeriod(String resetPeriod) { this.resetPeriod = resetPeriod; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
