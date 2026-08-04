package com.lingque.geo.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lingque.geo.ai.config.AiProviderConfig;
import com.lingque.geo.ai.config.AiProviderProperties;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.security.SecretEncryptionService;
import com.lingque.geo.visibility.entity.VisibilityProviderConfig;
import com.lingque.geo.visibility.mapper.VisibilityProviderConfigMapper;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * AI Provider 配置解析服务。
 *
 * <p>优先级：数据库按用户/租户覆盖配置 > 环境变量默认配置。
 */
@Service
public class AiProviderConfigService {

    private final AiProviderProperties properties;
    private final VisibilityProviderConfigMapper dbConfigMapper;
    private final TenantGuard tenantGuard;
    private final SecretEncryptionService secretEncryptionService;

    public AiProviderConfigService(AiProviderProperties properties,
                                   VisibilityProviderConfigMapper dbConfigMapper,
                                   TenantGuard tenantGuard,
                                   SecretEncryptionService secretEncryptionService) {
        this.properties = properties;
        this.dbConfigMapper = dbConfigMapper;
        this.tenantGuard = tenantGuard;
        this.secretEncryptionService = secretEncryptionService;
    }

    /**
     * 解析指定租户、场景下的生效 Provider 配置。
     *
     * <p>若数据库中存在按用户/租户覆盖配置，则覆盖环境变量默认值。
     */
    public AiProviderConfig resolve(Long tenantId, String providerCode, AiScenario scenario) {
        if (tenantId == null) {
            tenantId = tenantGuard.getTenantIdOrNull();
            if (tenantId == null) {
                tenantId = 0L;
            }
        }

        AiProviderProperties.ProviderConfig defaultConfig = properties.getProvider(providerCode)
                .effective(scenario);

        VisibilityProviderConfig dbConfig = findDbConfig(tenantId, providerCode, scenario);

        return merge(defaultConfig, dbConfig, providerCode, scenario, tenantId);
    }

    /**
     * 获取某场景下所有可用的 Provider 配置列表。
     *
     * <p>基于环境变量配置中的 provider 列表解析，不依赖 Provider 注册表，避免循环依赖。
     */
    public List<AiProviderConfig> resolveAvailable(Long tenantId, AiScenario scenario) {
        return properties.getProviders().keySet().stream()
                .map(code -> resolve(tenantId, code, scenario))
                .filter(AiProviderConfig::available)
                .toList();
    }

    private VisibilityProviderConfig findDbConfig(Long tenantId, String providerCode, AiScenario scenario) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            // Background work without an owning user may use environment defaults,
            // but must never borrow another user's secret configuration.
            return null;
        }
        Long effectiveTenantId = tenantId != null ? tenantId : 0L;
        QueryWrapper<VisibilityProviderConfig> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .and(w -> w.eq("tenant_id", effectiveTenantId).or().eq("tenant_id", 0L))
                .eq("provider", providerCode)
                .eq("enabled", true)
                .eq("deleted", 0);

        if (scenario != null) {
            wrapper.and(w -> w.eq("scenario", scenario.name()).or().isNull("scenario"));
        } else {
            wrapper.isNull("scenario");
        }

        wrapper.orderByDesc("scenario")
                .orderByDesc("updated_at")
                .last("LIMIT 1");

        return dbConfigMapper.selectOne(wrapper);
    }

    private AiProviderConfig merge(AiProviderProperties.ProviderConfig defaultConfig,
                                   VisibilityProviderConfig dbConfig,
                                   String providerCode,
                                   AiScenario scenario,
                                   Long tenantId) {
        String baseUrl = defaultConfig.getBaseUrl();
        // Authenticated users must explicitly configure their own credential.
        // Environment credentials are retained only for system-owned background work.
        String apiKey = UserContext.getUserId() == null ? defaultConfig.getApiKey() : null;
        String model = defaultConfig.getModel();
        Integer timeoutSeconds = defaultConfig.getTimeoutSeconds();
        Integer maxRetries = defaultConfig.getMaxRetries();
        Integer dailyLimit = defaultConfig.getDailyLimit();
        Integer concurrencyLimit = defaultConfig.getConcurrencyLimit();
        BigDecimal costPer1kPrompt = defaultConfig.getCostPer1kPrompt();
        BigDecimal costPer1kCompletion = defaultConfig.getCostPer1kCompletion();

        if (dbConfig != null) {
            if (dbConfig.getBaseUrl() != null) {
                baseUrl = dbConfig.getBaseUrl();
            }
            if (dbConfig.getApiKeyEncrypted() != null && !dbConfig.getApiKeyEncrypted().isBlank()) {
                apiKey = secretEncryptionService.decrypt(dbConfig.getApiKeyEncrypted());
            }
            if (dbConfig.getModel() != null) {
                model = dbConfig.getModel();
            }
            if (dbConfig.getTimeoutSeconds() != null) {
                timeoutSeconds = dbConfig.getTimeoutSeconds();
            }
            if (dbConfig.getMaxRetries() != null) {
                maxRetries = dbConfig.getMaxRetries();
            }
            if (dbConfig.getDailyLimit() != null) {
                dailyLimit = dbConfig.getDailyLimit();
            }
            if (dbConfig.getConcurrencyLimit() != null) {
                concurrencyLimit = dbConfig.getConcurrencyLimit();
            }
            if (dbConfig.getCostPer1kPrompt() != null) {
                costPer1kPrompt = dbConfig.getCostPer1kPrompt();
            }
            if (dbConfig.getCostPer1kCompletion() != null) {
                costPer1kCompletion = dbConfig.getCostPer1kCompletion();
            }
        }

        return new AiProviderConfig(
                providerCode,
                baseUrl,
                apiKey,
                model,
                timeoutSeconds,
                maxRetries,
                dailyLimit,
                concurrencyLimit,
                costPer1kPrompt,
                costPer1kCompletion,
                scenario,
                tenantId
        );
    }
}
