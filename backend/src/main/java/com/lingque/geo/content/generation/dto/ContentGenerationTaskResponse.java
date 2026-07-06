package com.lingque.geo.content.generation.dto;

public record ContentGenerationTaskResponse(
        String recordId,
        String status,
        String message,
        ContentGenerationResponse result
) {
}
