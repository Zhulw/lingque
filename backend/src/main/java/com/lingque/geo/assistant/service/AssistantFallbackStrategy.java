package com.lingque.geo.assistant.service;

import com.lingque.geo.ai.fallback.AiFallbackRegistry;
import com.lingque.geo.ai.fallback.AiFallbackStrategy;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

/**
 * 运营小助理 AI 调用降级策略。
 *
 * <p>当所有 AI Provider 均不可用时，返回友好的本地兜底回复，保证助理始终可交互。
 */
@Component
public class AssistantFallbackStrategy implements AiFallbackStrategy {

    private final AiFallbackRegistry fallbackRegistry;

    public AssistantFallbackStrategy(AiFallbackRegistry fallbackRegistry) {
        this.fallbackRegistry = fallbackRegistry;
    }

    @PostConstruct
    public void register() {
        fallbackRegistry.register(AiScenario.ASSISTANT, this);
    }

    @Override
    public AiChatResponse fallback(AiChatRequest request) {
        String reply = "抱歉，AI 服务暂时有点忙，我先给你一个本地答复：\n\n"
            + "你可以随时问我关于 GEO 运营、套餐额度、内容创作、关键词挖掘的问题。"
            + "如果问题比较急，建议先去左侧菜单的【GEO 驾驶舱】查看数据概览，或联系专属运营同学。";
        return AiChatResponse.fallback("local", reply);
    }
}
