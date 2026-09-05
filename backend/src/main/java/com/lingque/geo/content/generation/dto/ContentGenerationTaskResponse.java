package com.lingque.geo.content.generation.dto;

public record ContentGenerationTaskResponse(
        String recordId,
        String status,
        String message,
        ContentGenerationResponse result,
        Integer progress,
        String progressStage
) {
    public ContentGenerationTaskResponse(String recordId, String status, String message,
                                         ContentGenerationResponse result) {
        this(recordId, status, message, result, null, null);
    }
}
