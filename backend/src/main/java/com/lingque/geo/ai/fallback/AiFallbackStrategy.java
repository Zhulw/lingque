package com.lingque.geo.ai.fallback;

import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;

/**
 * AI 调用降级策略接口。
 *
 * <p>当所有 Provider 均调用失败时，若业务场景允许，可返回降级结果保证基础可用性。
 */
@FunctionalInterface
public interface AiFallbackStrategy {

    /**
     * 执行降级，返回替代结果。
     *
     * @param request 原始请求
     * @return 降级响应
     */
    AiChatResponse fallback(AiChatRequest request);
}
