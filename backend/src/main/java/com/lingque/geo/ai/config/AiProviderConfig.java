package com.lingque.geo.ai.config;

import com.lingque.geo.ai.model.AiScenario;
import java.math.BigDecimal;

/**
 * AI Provider 生效配置值对象。
 *
 * <p>由 {@link AiProviderConfigService} 根据环境变量默认配置 + 数据库租户覆盖配置解析得到。
 */
public record AiProviderConfig(
        String provider,
        String baseUrl,
        String apiKey,
        String model,
        Integer timeoutSeconds,
        Integer maxRetries,
        Integer dailyLimit,
        Integer concurrencyLimit,
        BigDecimal costPer1kPrompt,
        BigDecimal costPer1kCompletion,
        AiScenario scenario,
        Long tenantId
) {

    public boolean available() {
        return baseUrl != null && !baseUrl.isBlank()
                && apiKey != null && !apiKey.isBlank()
                && model != null && !model.isBlank();
    }
}
