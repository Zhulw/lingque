package com.lingque.geo.knowledge.dto;

import java.util.List;

public record KnowledgeImportResponse(
        int importedCount,
        List<Long> itemIds,
        String message
) {
}
