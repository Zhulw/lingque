package com.lingque.geo.ai.model;

/**
 * AI 聊天消息（用于多轮对话上下文）。
 *
 * @param role    消息角色，如 user / assistant
 * @param content 消息内容
 */
public record AiChatMessage(String role, String content) {
}
