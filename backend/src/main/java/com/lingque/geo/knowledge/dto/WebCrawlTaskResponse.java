package com.lingque.geo.knowledge.dto;

import java.util.List;

public record WebCrawlTaskResponse(
        Long id,
        Long tenantId,
        Long brandProfileId,
        String name,
        List<String> urls,
        String status,
        Integer totalUrls,
        Integer completedUrls,
        Integer extractedItems,
        Integer importedItems,
        Integer progress,
        String progressStage,
        List<WebCrawlResult> results,
        String errorMessage,
        String createdAt,
        String updatedAt
) {
}
