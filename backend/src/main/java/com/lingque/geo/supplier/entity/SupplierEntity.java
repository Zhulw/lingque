package com.lingque.geo.supplier.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.OffsetDateTime;

@TableName("supplier")
public class SupplierEntity {
    @TableId(type = IdType.ASSIGN_ID)
    public Long id;

    public String code;

    public String name;

    public String type;

    public String baseUrl;

    public String apiDocUrl;

    public String apiKey;

    public String apiSecret;

    public String signType;

    public String healthPath;

    public String mediaListPath;

    public String orderCreatePath;

    public String orderStatusPath;

    public Integer priority;

    public Boolean isActive;

    public String description;

    @TableLogic
    public Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    public OffsetDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    public OffsetDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getApiDocUrl() { return apiDocUrl; }
    public void setApiDocUrl(String apiDocUrl) { this.apiDocUrl = apiDocUrl; }
    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public String getApiSecret() { return apiSecret; }
    public void setApiSecret(String apiSecret) { this.apiSecret = apiSecret; }
    public String getSignType() { return signType; }
    public void setSignType(String signType) { this.signType = signType; }
    public String getHealthPath() { return healthPath; }
    public void setHealthPath(String healthPath) { this.healthPath = healthPath; }
    public String getMediaListPath() { return mediaListPath; }
    public void setMediaListPath(String mediaListPath) { this.mediaListPath = mediaListPath; }
    public String getOrderCreatePath() { return orderCreatePath; }
    public void setOrderCreatePath(String orderCreatePath) { this.orderCreatePath = orderCreatePath; }
    public String getOrderStatusPath() { return orderStatusPath; }
    public void setOrderStatusPath(String orderStatusPath) { this.orderStatusPath = orderStatusPath; }
    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
