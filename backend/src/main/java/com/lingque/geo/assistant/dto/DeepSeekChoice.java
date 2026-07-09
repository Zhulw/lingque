package com.lingque.geo.assistant.dto;

/**
 * DeepSeek 返回的 choices 项
 */
public record DeepSeekChoice(
    int index,
    DeepSeekMessage message
) {
}
