package com.lingque.geo.file.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.OffsetDateTime;

@TableName("file_record")
public class FileRecordEntity {
  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public Long tenantId;

  public String fileName;

  public String originalName;

  public String filePath;

  public String fileUrl;

  public Long fileSize;

  public String fileType;

  public String mimeType;

  public String storageType;

  public String thumbnailPath;

  public String thumbnailUrl;

  public String thumbnailStatus;

  public Integer thumbnailWidth;

  public Integer thumbnailHeight;

  public Long thumbnailSize;

  public Long createdBy;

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
  public String getFileName() { return fileName; }
  public void setFileName(String fileName) { this.fileName = fileName; }
  public String getOriginalName() { return originalName; }
  public void setOriginalName(String originalName) { this.originalName = originalName; }
  public String getFilePath() { return filePath; }
  public void setFilePath(String filePath) { this.filePath = filePath; }
  public String getFileUrl() { return fileUrl; }
  public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
  public Long getFileSize() { return fileSize; }
  public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
  public String getFileType() { return fileType; }
  public void setFileType(String fileType) { this.fileType = fileType; }
  public String getMimeType() { return mimeType; }
  public void setMimeType(String mimeType) { this.mimeType = mimeType; }
  public String getStorageType() { return storageType; }
  public void setStorageType(String storageType) { this.storageType = storageType; }
  public String getThumbnailPath() { return thumbnailPath; }
  public void setThumbnailPath(String thumbnailPath) { this.thumbnailPath = thumbnailPath; }
  public String getThumbnailUrl() { return thumbnailUrl; }
  public void setThumbnailUrl(String thumbnailUrl) { this.thumbnailUrl = thumbnailUrl; }
  public String getThumbnailStatus() { return thumbnailStatus; }
  public void setThumbnailStatus(String thumbnailStatus) { this.thumbnailStatus = thumbnailStatus; }
  public Integer getThumbnailWidth() { return thumbnailWidth; }
  public void setThumbnailWidth(Integer thumbnailWidth) { this.thumbnailWidth = thumbnailWidth; }
  public Integer getThumbnailHeight() { return thumbnailHeight; }
  public void setThumbnailHeight(Integer thumbnailHeight) { this.thumbnailHeight = thumbnailHeight; }
  public Long getThumbnailSize() { return thumbnailSize; }
  public void setThumbnailSize(Long thumbnailSize) { this.thumbnailSize = thumbnailSize; }
  public Long getCreatedBy() { return createdBy; }
  public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
  public Integer getDeleted() { return deleted; }
  public void setDeleted(Integer deleted) { this.deleted = deleted; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
  public OffsetDateTime getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
