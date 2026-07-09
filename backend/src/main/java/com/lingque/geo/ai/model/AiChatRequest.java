package com.lingque.geo.ai.model;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * AI 聊天请求模型。
 *
 * @param systemPrompt 系统提示词
 * @param userPrompt   用户提示词
 * @param params       额外参数（如 temperature、max_tokens 等）
 * @param scenario     调用场景
 * @param traceId      业务追踪 ID
 * @param messages     多轮对话历史（system / user 之外的消息）
 */
public record AiChatRequest(
        String systemPrompt,
        String userPrompt,
        Map<String, Object> params,
        AiScenario scenario,
        String traceId,
        List<AiChatMessage> messages
) {

    public AiChatRequest {
        params = params == null ? Collections.emptyMap() : Map.copyOf(params);
        messages = messages == null ? Collections.emptyList() : List.copyOf(messages);
    }

    public AiChatRequest(String systemPrompt, String userPrompt) {
        this(systemPrompt, userPrompt, Collections.emptyMap(), null, null, Collections.emptyList());
    }

    public AiChatRequest(String systemPrompt, String userPrompt, Map<String, Object> params) {
        this(systemPrompt, userPrompt, params, null, null, Collections.emptyList());
    }

    public AiChatRequest(String systemPrompt, String userPrompt, Map<String, Object> params,
                         AiScenario scenario, String traceId) {
        this(systemPrompt, userPrompt, params, scenario, traceId, Collections.emptyList());
    }

    public AiChatRequest(String systemPrompt, String userPrompt, Map<String, Object> params,
                         List<AiChatMessage> messages) {
        this(systemPrompt, userPrompt, params, null, null, messages);
    }

    public AiChatRequest withScenario(AiScenario scenario) {
        return new AiChatRequest(systemPrompt, userPrompt, params, scenario, traceId, messages);
    }

    public AiChatRequest withTraceId(String traceId) {
        return new AiChatRequest(systemPrompt, userPrompt, params, scenario, traceId, messages);
    }
}
