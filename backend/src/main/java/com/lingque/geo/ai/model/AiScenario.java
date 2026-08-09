package com.lingque.geo.ai.model;

/**
 * AI 调用场景枚举。
 *
 * <p>用于区分不同业务域的 LLM 调用，便于按场景配置 Provider、限流、成本核算与监控。
 */
public enum AiScenario {
    VISIBILITY,
    CONTENT_GENERATION,
    KEYWORD_EXPAND,
    EEAT,
    RECHECK,
    ASSISTANT,
    CRAWLER,
    OPTIMIZER,
    WEB_CRAWL,
    GEO_WORKBENCH
}
