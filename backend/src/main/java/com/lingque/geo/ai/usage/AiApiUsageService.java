package com.lingque.geo.ai.usage;

import com.lingque.geo.ai.entity.AiApiUsageEntity;
import com.lingque.geo.ai.mapper.AiApiUsageMapper;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * AI API 调用记录服务。
 *
 * <p>统一记录所有 LLM 调用的 tenant、scenario、provider、model、token、耗时、成本与状态。
 */
@Service
public class AiApiUsageService {

    private static final Logger logger = LoggerFactory.getLogger(AiApiUsageService.class);

    private final AiApiUsageMapper usageMapper;
    private final AiCostCalculator costCalculator;

    public AiApiUsageService(AiApiUsageMapper usageMapper, AiCostCalculator costCalculator) {
        this.usageMapper = usageMapper;
        this.costCalculator = costCalculator;
    }

    /**
     * 记录一次成功的 AI 调用。
     */
    public void recordSuccess(Long tenantId,
                              Long userId,
                              AiScenario scenario,
                              String bizTraceId,
                              com.lingque.geo.ai.config.AiProviderConfig config,
                              AiChatResponse response) {
        try {
            AiApiUsageEntity entity = new AiApiUsageEntity();
            entity.setTenantId(tenantId);
            entity.setUserId(userId);
            entity.setScenario(scenario == null ? null : scenario.name());
            entity.setBizTraceId(bizTraceId);
            entity.setProvider(response.provider());
            entity.setModel(response.model());
            entity.setPromptTokens(response.promptTokens());
            entity.setCompletionTokens(response.completionTokens());
            entity.setTotalTokens(response.totalTokens());
            entity.setDurationMs(response.durationMs());
            entity.setStatus(response.fallback() ? "FALLBACK" : "SUCCESS");
            entity.setErrorCode(null);
            entity.setErrorMessage(null);
            entity.setEstimatedCost(calculateCost(config, response));
            entity.setCreatedAt(LocalDateTime.now());
            usageMapper.insert(entity);
        } catch (Exception e) {
            logger.warn("记录 AI 调用用量失败，不影响业务", e);
        }
    }

    /**
     * 记录一次失败的 AI 调用。
     */
    public void recordFailure(Long tenantId,
                              Long userId,
                              AiScenario scenario,
                              String bizTraceId,
                              String provider,
                              String model,
                              Long durationMs,
                              String errorCode,
                              String errorMessage) {
        try {
            AiApiUsageEntity entity = new AiApiUsageEntity();
            entity.setTenantId(tenantId);
            entity.setUserId(userId);
            entity.setScenario(scenario == null ? null : scenario.name());
            entity.setBizTraceId(bizTraceId);
            entity.setProvider(provider);
            entity.setModel(model);
            entity.setPromptTokens(0);
            entity.setCompletionTokens(0);
            entity.setTotalTokens(0);
            entity.setDurationMs(durationMs);
            entity.setStatus("FAILED");
            entity.setErrorCode(errorCode);
            entity.setErrorMessage(truncate(errorMessage, 500));
            entity.setEstimatedCost(BigDecimal.ZERO);
            entity.setCreatedAt(LocalDateTime.now());
            usageMapper.insert(entity);
        } catch (Exception e) {
            logger.warn("记录 AI 调用失败用量失败，不影响业务", e);
        }
    }

    private BigDecimal calculateCost(com.lingque.geo.ai.config.AiProviderConfig config, AiChatResponse response) {
        if (config == null) {
            return BigDecimal.ZERO;
        }
        return costCalculator.estimate(config, response.promptTokens(), response.completionTokens());
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
