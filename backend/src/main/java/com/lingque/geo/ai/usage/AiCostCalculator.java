package com.lingque.geo.ai.usage;

import com.lingque.geo.ai.config.AiProviderConfig;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

/**
 * AI 调用成本估算器。
 *
 * <p>根据 prompt / completion tokens 与配置的每 1K tokens 单价估算成本。
 * 不同厂商计费单位不同，此处按 "每 1K tokens" 统一估算，后续可对接真实账单接口校准。
 */
@Component
public class AiCostCalculator {

    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);
    private static final int SCALE = 10;

    /**
     * 估算单次调用成本。
     *
     * @param config           Provider 生效配置
     * @param promptTokens     输入 token 数
     * @param completionTokens 输出 token 数
     * @return 估算成本，无 token 数据时返回 0
     */
    public BigDecimal estimate(AiProviderConfig config, Integer promptTokens, Integer completionTokens) {
        if (config == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal cost = BigDecimal.ZERO;
        if (promptTokens != null && promptTokens > 0 && config.costPer1kPrompt() != null) {
            cost = cost.add(config.costPer1kPrompt()
                    .multiply(BigDecimal.valueOf(promptTokens))
                    .divide(THOUSAND, SCALE, RoundingMode.HALF_UP));
        }
        if (completionTokens != null && completionTokens > 0 && config.costPer1kCompletion() != null) {
            cost = cost.add(config.costPer1kCompletion()
                    .multiply(BigDecimal.valueOf(completionTokens))
                    .divide(THOUSAND, SCALE, RoundingMode.HALF_UP));
        }
        return cost;
    }
}
