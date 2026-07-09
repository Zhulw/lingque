package com.lingque.geo.assistant.dto;

import java.util.List;

/**
 * DeepSeek /chat/completions 响应体
 */
public record DeepSeekChatResponse(
    String id,
    String object,
    long created,
    String model,
    List<DeepSeekChoice> choices
) {
}
