package com.lingque.geo.visibility.dto;

public record AiChatResult(
        String provider,
        String model,
        String answer,
        Integer promptTokens,
        Integer completionTokens,
        Integer totalTokens,
        Long durationMs,
        String rawJson
) {
}
