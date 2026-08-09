package com.lingque.geo.ai.config;

import com.lingque.geo.ai.model.AiScenario;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI Provider 非敏感默认值（用于初始化前端表单）。
 *
 * <p>API Key、Base URL 与模型的用户覆盖值由个人设置保存到数据库；
 * 此处只提供首次配置时展示的非敏感缺省值。
 */
@Component
@ConfigurationProperties(prefix = "lingque.ai")
public class AiProviderProperties {

    private Map<String, ProviderConfig> providers = new HashMap<>();

    public Map<String, ProviderConfig> getProviders() {
        return providers;
    }

    public void setProviders(Map<String, ProviderConfig> providers) {
        this.providers = providers == null ? new HashMap<>() : providers;
    }

    public ProviderConfig getProvider(String code) {
        return providers.getOrDefault(code, new ProviderConfig());
    }

    public static class ProviderConfig {

        private String baseUrl;
        private String apiKey;
        private String model;
        private Integer timeoutSeconds = 60;
        private Integer maxRetries = 2;
        private Integer dailyLimit;
        private Integer concurrencyLimit = 1;
        private BigDecimal costPer1kPrompt = BigDecimal.ZERO;
        private BigDecimal costPer1kCompletion = BigDecimal.ZERO;
        private Map<AiScenario, ScenarioConfig> scenarios = new EnumMap<>(AiScenario.class);

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public Integer getTimeoutSeconds() {
            return timeoutSeconds;
        }

        public void setTimeoutSeconds(Integer timeoutSeconds) {
            this.timeoutSeconds = timeoutSeconds;
        }

        public Integer getMaxRetries() {
            return maxRetries;
        }

        public void setMaxRetries(Integer maxRetries) {
            this.maxRetries = maxRetries;
        }

        public Integer getDailyLimit() {
            return dailyLimit;
        }

        public void setDailyLimit(Integer dailyLimit) {
            this.dailyLimit = dailyLimit;
        }

        public Integer getConcurrencyLimit() {
            return concurrencyLimit;
        }

        public void setConcurrencyLimit(Integer concurrencyLimit) {
            this.concurrencyLimit = concurrencyLimit;
        }

        public BigDecimal getCostPer1kPrompt() {
            return costPer1kPrompt;
        }

        public void setCostPer1kPrompt(BigDecimal costPer1kPrompt) {
            this.costPer1kPrompt = costPer1kPrompt;
        }

        public BigDecimal getCostPer1kCompletion() {
            return costPer1kCompletion;
        }

        public void setCostPer1kCompletion(BigDecimal costPer1kCompletion) {
            this.costPer1kCompletion = costPer1kCompletion;
        }

        public Map<AiScenario, ScenarioConfig> getScenarios() {
            return scenarios;
        }

        public void setScenarios(Map<AiScenario, ScenarioConfig> scenarios) {
            this.scenarios = scenarios == null ? new EnumMap<>(AiScenario.class) : scenarios;
        }

        /**
         * 获取指定场景生效的配置，未配置则返回自身。
         */
        public ProviderConfig effective(AiScenario scenario) {
            if (scenario == null) {
                return this;
            }
            ScenarioConfig override = scenarios.get(scenario);
            if (override == null) {
                return this;
            }
            ProviderConfig effective = new ProviderConfig();
            effective.baseUrl = firstNonNull(override.getBaseUrl(), baseUrl);
            effective.apiKey = firstNonNull(override.getApiKey(), apiKey);
            effective.model = firstNonNull(override.getModel(), model);
            effective.timeoutSeconds = firstNonNull(override.getTimeoutSeconds(), timeoutSeconds);
            effective.maxRetries = firstNonNull(override.getMaxRetries(), maxRetries);
            effective.dailyLimit = firstNonNull(override.getDailyLimit(), dailyLimit);
            effective.concurrencyLimit = firstNonNull(override.getConcurrencyLimit(), concurrencyLimit);
            effective.costPer1kPrompt = firstNonNull(override.getCostPer1kPrompt(), costPer1kPrompt);
            effective.costPer1kCompletion = firstNonNull(override.getCostPer1kCompletion(), costPer1kCompletion);
            return effective;
        }

        private static <T> T firstNonNull(T first, T second) {
            return first != null ? first : second;
        }
    }

    public static class ScenarioConfig {

        private String baseUrl;
        private String apiKey;
        private String model;
        private Integer timeoutSeconds;
        private Integer maxRetries;
        private Integer dailyLimit;
        private Integer concurrencyLimit;
        private BigDecimal costPer1kPrompt;
        private BigDecimal costPer1kCompletion;

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public Integer getTimeoutSeconds() {
            return timeoutSeconds;
        }

        public void setTimeoutSeconds(Integer timeoutSeconds) {
            this.timeoutSeconds = timeoutSeconds;
        }

        public Integer getMaxRetries() {
            return maxRetries;
        }

        public void setMaxRetries(Integer maxRetries) {
            this.maxRetries = maxRetries;
        }

        public Integer getDailyLimit() {
            return dailyLimit;
        }

        public void setDailyLimit(Integer dailyLimit) {
            this.dailyLimit = dailyLimit;
        }

        public Integer getConcurrencyLimit() {
            return concurrencyLimit;
        }

        public void setConcurrencyLimit(Integer concurrencyLimit) {
            this.concurrencyLimit = concurrencyLimit;
        }

        public BigDecimal getCostPer1kPrompt() {
            return costPer1kPrompt;
        }

        public void setCostPer1kPrompt(BigDecimal costPer1kPrompt) {
            this.costPer1kPrompt = costPer1kPrompt;
        }

        public BigDecimal getCostPer1kCompletion() {
            return costPer1kCompletion;
        }

        public void setCostPer1kCompletion(BigDecimal costPer1kCompletion) {
            this.costPer1kCompletion = costPer1kCompletion;
        }
    }
}
