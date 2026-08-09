package com.lingque.geo.subscription.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.OffsetDateTime;

/**
 * 额度使用预警记录实体。
 *
 * <p>记录某租户某资源类型已触发的预警等级，避免重复通知。
 */
@TableName("quota_warning_record")
public class QuotaWarningRecordEntity {

    @TableId(type = IdType.ASSIGN_ID)
    public Long id;
    public Long tenantId;
    public String resourceType;
    public Integer warningLevel;
    public OffsetDateTime sentAt;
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
    public Integer getWarningLevel() { return warningLevel; }
    public void setWarningLevel(Integer warningLevel) { this.warningLevel = warningLevel; }
    public OffsetDateTime getSentAt() { return sentAt; }
    public void setSentAt(OffsetDateTime sentAt) { this.sentAt = sentAt; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
