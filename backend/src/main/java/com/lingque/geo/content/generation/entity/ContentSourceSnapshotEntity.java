package com.lingque.geo.content.generation.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;

@TableName("content_source_snapshot")
public class ContentSourceSnapshotEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;
    private Long generationRecordId;

    private String brandSnapshotJson;
    private String keywordSnapshotJson;
    private String visibilityRiskSnapshotJson;
    private String manualContext;

    private LocalDateTime createdAt;

    @TableLogic
    private Integer deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }

    public Long getGenerationRecordId() { return generationRecordId; }
    public void setGenerationRecordId(Long generationRecordId) { this.generationRecordId = generationRecordId; }

    public String getBrandSnapshotJson() { return brandSnapshotJson; }
    public void setBrandSnapshotJson(String brandSnapshotJson) { this.brandSnapshotJson = brandSnapshotJson; }

    public String getKeywordSnapshotJson() { return keywordSnapshotJson; }
    public void setKeywordSnapshotJson(String keywordSnapshotJson) { this.keywordSnapshotJson = keywordSnapshotJson; }

    public String getVisibilityRiskSnapshotJson() { return visibilityRiskSnapshotJson; }
    public void setVisibilityRiskSnapshotJson(String visibilityRiskSnapshotJson) { this.visibilityRiskSnapshotJson = visibilityRiskSnapshotJson; }

    public String getManualContext() { return manualContext; }
    public void setManualContext(String manualContext) { this.manualContext = manualContext; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}
