package com.lingque.geo.knowledge.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.OffsetDateTime;

@TableName("web_crawl_task")
public class WebCrawlTaskEntity {

    @TableId(type = IdType.ASSIGN_ID)
    public Long id;

    public Long tenantId;

    public Long userId;

    public Long brandProfileId;

    public String name;

    public String urlsJson;

    public String status;

    public Integer totalUrls;

    public Integer completedUrls;

    public Integer extractedItems;

    public Integer importedItems;

    public Integer progress;

    public String progressStage;

    public String resultJson;

    public String errorMessage;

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
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getBrandProfileId() { return brandProfileId; }
    public void setBrandProfileId(Long brandProfileId) { this.brandProfileId = brandProfileId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getUrlsJson() { return urlsJson; }
    public void setUrlsJson(String urlsJson) { this.urlsJson = urlsJson; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getTotalUrls() { return totalUrls; }
    public void setTotalUrls(Integer totalUrls) { this.totalUrls = totalUrls; }
    public Integer getCompletedUrls() { return completedUrls; }
    public void setCompletedUrls(Integer completedUrls) { this.completedUrls = completedUrls; }
    public Integer getExtractedItems() { return extractedItems; }
    public void setExtractedItems(Integer extractedItems) { this.extractedItems = extractedItems; }
    public Integer getImportedItems() { return importedItems; }
    public void setImportedItems(Integer importedItems) { this.importedItems = importedItems; }
    public Integer getProgress() { return progress; }
    public void setProgress(Integer progress) { this.progress = progress; }
    public String getProgressStage() { return progressStage; }
    public void setProgressStage(String progressStage) { this.progressStage = progressStage; }
    public String getResultJson() { return resultJson; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
