package com.lingque.geo.assistant.dto;

/**
 * DeepSeek 对话消息
 */
public record DeepSeekMessage(
    String role,
    String content
) {
}
