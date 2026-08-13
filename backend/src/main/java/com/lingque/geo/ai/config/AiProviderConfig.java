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
        Long tenantId,
        KeySource keySource
) {

    /** 当前生效 API Key 的来源：用户个人 > 公司共享 > 平台兜底。 */
    public enum KeySource {
        /** 用户个人配置的 Key，仅本人可用 */
        PERSONAL,
        /** 企业管理员配置的公司共享 Key，同企业所有账号共用 */
        COMPANY,
        /** 平台统一兜底 Key，开箱即用 */
        PLATFORM,
        /** 未配置 Key */
        NONE
    }

    public boolean available() {
        return baseUrl != null && !baseUrl.isBlank()
                && apiKey != null && !apiKey.isBlank()
                && model != null && !model.isBlank();
    }
}
