package com.lingque.geo.ai.provider;

import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;

/**
 * AI Provider 统一接口。
 *
 * <p>所有 LLM/GEO 厂商实现均需实现此接口，并通过 {@link com.lingque.geo.ai.config.AiProviderRegistry} 注册。
 */
public interface AiProvider {

    /**
     * 厂商唯一代码，如 deepseek、kimi、qwen。
     */
    String code();

    /**
     * 执行一次对话调用。
     *
     * @param request 请求
     * @return 响应
     * @throws com.lingque.geo.ai.exception.AiException 调用失败时抛出
     */
    AiChatResponse chat(AiChatRequest request);
}
