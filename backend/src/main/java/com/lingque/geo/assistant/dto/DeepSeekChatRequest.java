package com.lingque.geo.assistant.dto;

import java.util.List;

/**
 * DeepSeek /chat/completions 请求体
 */
public record DeepSeekChatRequest(
    String model,
    List<DeepSeekMessage> messages,
    Double temperature
) {
}
