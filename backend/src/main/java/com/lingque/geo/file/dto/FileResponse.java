package com.lingque.geo.file.dto;

import com.lingque.geo.file.entity.FileRecordEntity;
import java.time.OffsetDateTime;

public record FileResponse(
    Long id,
    Long tenantId,
    String fileName,
    String originalName,
    String filePath,
    String fileUrl,
    Long fileSize,
    String fileType,
    String mimeType,
    String storageType,
    String thumbnailUrl,
    String thumbnailStatus,
    Integer thumbnailWidth,
    Integer thumbnailHeight,
    Long thumbnailSize,
    Long createdBy,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
  public static FileResponse from(FileRecordEntity entity) {
    return new FileResponse(
        entity.id,
        entity.tenantId,
        entity.fileName,
        entity.originalName,
        entity.filePath,
        entity.fileUrl,
        entity.fileSize,
        entity.fileType,
        entity.mimeType,
        entity.storageType,
        entity.thumbnailUrl,
        entity.thumbnailStatus,
        entity.thumbnailWidth,
        entity.thumbnailHeight,
        entity.thumbnailSize,
        entity.createdBy,
        entity.createdAt,
        entity.updatedAt
    );
  }
}
