package com.lingque.geo.ai.model;

/**
 * AI 聊天响应模型。
 *
 * @param provider         厂商代码，如 deepseek、kimi
 * @param model            实际使用的模型名称
 * @param answer           模型返回的文本答案
 * @param promptTokens     输入 token 数
 * @param completionTokens 输出 token 数
 * @param totalTokens      总 token 数
 * @param durationMs       调用耗时（毫秒）
 * @param rawJson          原始响应 JSON
 * @param fallback         是否为降级结果
 */
public record AiChatResponse(
        String provider,
        String model,
        String answer,
        Integer promptTokens,
        Integer completionTokens,
        Integer totalTokens,
        Long durationMs,
        String rawJson,
        boolean fallback
) {

    public AiChatResponse {
        fallback = fallback || false;
    }

    public AiChatResponse(String provider, String model, String answer) {
        this(provider, model, answer, null, null, null, null, null, false);
    }

    public static AiChatResponse fallback(String provider, String answer) {
        return new AiChatResponse(provider, "fallback", answer, 0, 0, 0, 0L, null, true);
    }
}
