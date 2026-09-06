package com.lingque.geo.asset.dto;

import java.util.List;
import java.util.Map;

public final class AssetDtos {

    private AssetDtos() {
    }

    public record AssetResponse(
            String id,
            String tenantId,
            String brandProfileId,
            String knowledgeItemId,
            String fileId,
            String assetType,
            String assetRole,
            String title,
            String description,
            Integer sortOrder,
            String fileName,
            String originalName,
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
            Long knowledgeCount,
            String createdAt,
            String updatedAt
    ) {
    }

    public record AssetCreateRequest(
            String brandProfileId,
            String knowledgeItemId,
            String fileId,
            String assetType,
            String assetRole,
            String title,
            String description,
            Integer sortOrder
    ) {
    }

    public record AssetUpdateRequest(
            String assetType,
            String assetRole,
            String title,
            String description,
            Integer sortOrder
    ) {
    }

    public record AssetSummaryResponse(
            long total,
            long imageCount,
            long documentCount,
            long videoCount,
            Map<String, Long> roleCounts
    ) {
    }

    public record AssetRelationRequest(
            String assetId,
            String knowledgeItemId,
            String relationType,
            Integer evidenceStrength,
            String quoteText,
            Integer pageNo,
            String remark
    ) {
    }

    public record AssetRelationResponse(
            String id,
            String tenantId,
            String brandProfileId,
            String assetId,
            String knowledgeItemId,
            String relationType,
            Integer evidenceStrength,
            String quoteText,
            Integer pageNo,
            String remark,
            String assetTitle,
            String assetType,
            String fileName,
            String originalName,
            String fileUrl,
            Long fileSize,
            String fileType,
            String knowledgeTitle,
            String knowledgeCategory,
            String createdAt,
            String updatedAt
    ) {
    }

    public record BatchDeleteRequest(List<String> ids) {
    }

    public record BatchDeleteResponse(int deleted) {
    }
}
