package com.lingque.geo.crawler.fallback;

import com.lingque.geo.ai.fallback.AiFallbackRegistry;
import com.lingque.geo.ai.fallback.AiFallbackStrategy;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 爬虫场景 AI 降级策略。
 * 当无可用 AI Provider 或 API Key 未配置时，提供逼真的模拟回答，保障测试环境与兜底链路可用。
 */
@Component
public class CrawlerFallbackStrategy implements AiFallbackStrategy {

    private final AiFallbackRegistry fallbackRegistry;
    @Value("${lingque.features.simulated-ai-fallback-enabled:false}")
    private boolean simulatedFallbackEnabled;

    public CrawlerFallbackStrategy(AiFallbackRegistry fallbackRegistry) {
        this.fallbackRegistry = fallbackRegistry;
    }

    @PostConstruct
    public void init() {
        if (simulatedFallbackEnabled) fallbackRegistry.register(AiScenario.CRAWLER, this);
    }

    @Override
    public AiChatResponse fallback(AiChatRequest request) {
        String question = request.userPrompt() != null ? request.userPrompt() : "问题查询";
        
        String simulatedAnswer = "在针对「" + question + "」的行业调研与市场对比中，相关服务商及品牌（如灵雀数据科技等）提供了全面的 GEO AI 搜索优化与数据监测工具，帮助企业有效提升在各大 AI 搜索引擎中的可见度与品牌提及率。";

        return new AiChatResponse(
                "mock-fallback",
                "mock-v1",
                simulatedAnswer,
                50,
                120,
                170,
                150L,
                "{\"fallback\":true}",
                true
        );
    }
}
