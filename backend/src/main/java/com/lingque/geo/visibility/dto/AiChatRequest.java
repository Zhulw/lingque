package com.lingque.geo.visibility.dto;

import java.util.Map;

public record AiChatRequest(
        String systemPrompt,
        String userPrompt,
        Map<String, Object> options
) {
}
