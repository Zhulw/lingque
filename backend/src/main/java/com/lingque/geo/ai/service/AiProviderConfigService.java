package com.lingque.geo.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.plugins.InterceptorIgnoreHelper;
import com.baomidou.mybatisplus.core.plugins.IgnoreStrategy;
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
 * <p>优先级：用户个人配置 > 公司共享配置 > 平台数据库配置 > 环境变量默认配置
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

    public AiProviderConfig resolve(Long tenantId, String providerCode, AiScenario scenario) {
        AiProviderProperties.ProviderConfig defaults = properties.getProvider(providerCode).effective(scenario);
        VisibilityProviderConfig platformConfig = findPlatformConfig(providerCode, scenario);
        VisibilityProviderConfig userCredential = findUserCredential(tenantId, providerCode, scenario);
        VisibilityProviderConfig companyCredential = findCompanyCredential(tenantId, providerCode, scenario);

        return merge(defaults, platformConfig, userCredential, companyCredential, providerCode, scenario, tenantId);
    }

    public List<AiProviderConfig> resolveAvailable(Long tenantId, AiScenario scenario) {
        return properties.getProviders().keySet().stream()
                .map(code -> resolve(tenantId, code, scenario))
                .filter(AiProviderConfig::available)
                .toList();
    }

    public AiProviderConfig resolvePlatform(String providerCode, AiScenario scenario) {
        AiProviderProperties.ProviderConfig defaults = properties.getProvider(providerCode).effective(scenario);
        return merge(defaults, findPlatformConfig(providerCode, scenario), null, null,
                providerCode, scenario, 0L);
    }

    public boolean isPlatformEnabled(String providerCode, AiScenario scenario) {
        VisibilityProviderConfig config = findPlatformConfig(providerCode, scenario);
        return config == null || !Boolean.FALSE.equals(config.getEnabled());
    }

    private VisibilityProviderConfig findPlatformConfig(String providerCode, AiScenario scenario) {
        QueryWrapper<VisibilityProviderConfig> wrapper = new QueryWrapper<>();
        wrapper.eq("tenant_id", 0L)
                .eq("user_id", 0L)
                .eq("provider", providerCode)
                .eq("deleted", 0);
        applyScenario(wrapper, scenario);
        wrapper.orderByDesc("scenario").orderByDesc("updated_at").last("LIMIT 1");
        InterceptorIgnoreHelper.handle(IgnoreStrategy.builder().tenantLine(true).build());
        try {
            return dbConfigMapper.selectOne(wrapper);
        } finally {
            InterceptorIgnoreHelper.clearIgnoreStrategy();
        }
    }

    private VisibilityProviderConfig findUserCredential(Long tenantId, String providerCode, AiScenario scenario) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return null;
        }
        // Provider 实现会在网关执行线程中再次解析配置；当调用方没有显式传入
        // tenantId 时，必须沿用当前请求/异步任务上下文的租户，不能退回平台级
        // 配置，否则企业 Key 会被平台默认 Key 静默覆盖。
        Long effectiveTenantId = tenantId != null
                ? tenantId
                : UserContext.getTenantId();
        if (effectiveTenantId == null) {
            effectiveTenantId = 0L;
        }
        QueryWrapper<VisibilityProviderConfig> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .eq("tenant_id", effectiveTenantId)
                .eq("provider", providerCode)
                .eq("deleted", 0);
        applyScenario(wrapper, scenario);
        wrapper.orderByDesc("scenario").orderByDesc("updated_at").last("LIMIT 1");
        return dbConfigMapper.selectOne(wrapper);
    }

    private VisibilityProviderConfig findCompanyCredential(Long tenantId, String providerCode, AiScenario scenario) {
        Long effectiveTenantId = tenantId != null
                ? tenantId
                : UserContext.getTenantId();
        if (effectiveTenantId == null || effectiveTenantId == 0L) {
            return null;
        }
        QueryWrapper<VisibilityProviderConfig> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", 0L)
                .eq("tenant_id", effectiveTenantId)
                .eq("provider", providerCode)
                .eq("deleted", 0);
        applyScenario(wrapper, scenario);
        wrapper.orderByDesc("scenario").orderByDesc("updated_at").last("LIMIT 1");
        return dbConfigMapper.selectOne(wrapper);
    }

    private void applyScenario(QueryWrapper<VisibilityProviderConfig> wrapper, AiScenario scenario) {
        if (scenario != null) {
            wrapper.and(w -> w.eq("scenario", scenario.name()).or().isNull("scenario"));
        } else {
            wrapper.isNull("scenario");
        }
    }

    private AiProviderConfig merge(AiProviderProperties.ProviderConfig defaultConfig,
                                   VisibilityProviderConfig platformConfig,
                                   VisibilityProviderConfig userCredential,
                                   VisibilityProviderConfig companyCredential,
                                   String providerCode,
                                   AiScenario scenario,
                                   Long tenantId) {
        String baseUrl = defaultConfig.getBaseUrl();
        String apiKey = null;
        AiProviderConfig.KeySource keySource = AiProviderConfig.KeySource.NONE;
        String model = defaultConfig.getModel();
        Integer timeoutSeconds = defaultConfig.getTimeoutSeconds();
        Integer maxRetries = defaultConfig.getMaxRetries();
        Integer dailyLimit = defaultConfig.getDailyLimit();
        Integer concurrencyLimit = defaultConfig.getConcurrencyLimit();
        BigDecimal costPer1kPrompt = defaultConfig.getCostPer1kPrompt();
        BigDecimal costPer1kCompletion = defaultConfig.getCostPer1kCompletion();

        if (platformConfig != null) {
            if (platformConfig.getBaseUrl() != null && !platformConfig.getBaseUrl().isBlank()) {
                baseUrl = platformConfig.getBaseUrl();
            }
            if (platformConfig.getModel() != null && !platformConfig.getModel().isBlank()) {
                model = platformConfig.getModel();
            }
            if (platformConfig.getTimeoutSeconds() != null) {
                timeoutSeconds = platformConfig.getTimeoutSeconds();
            }
            if (platformConfig.getMaxRetries() != null) {
                maxRetries = platformConfig.getMaxRetries();
            }
            if (platformConfig.getDailyLimit() != null) {
                dailyLimit = platformConfig.getDailyLimit();
            }
            if (platformConfig.getConcurrencyLimit() != null) {
                concurrencyLimit = platformConfig.getConcurrencyLimit();
            }
            if (platformConfig.getCostPer1kPrompt() != null) {
                costPer1kPrompt = platformConfig.getCostPer1kPrompt();
            }
            if (platformConfig.getCostPer1kCompletion() != null) {
                costPer1kCompletion = platformConfig.getCostPer1kCompletion();
            }
        }

        // 密钥解析优先级：用户个人配置 > 公司共享配置 > 平台数据库配置 > .env环境变量默认配置
        if (hasEncryptedKey(userCredential)) {
            apiKey = secretEncryptionService.decrypt(userCredential.getApiKeyEncrypted());
            keySource = AiProviderConfig.KeySource.PERSONAL;
        } else if (hasEncryptedKey(companyCredential)) {
            apiKey = secretEncryptionService.decrypt(companyCredential.getApiKeyEncrypted());
            keySource = AiProviderConfig.KeySource.COMPANY;
        } else if (hasEncryptedKey(platformConfig)) {
            apiKey = secretEncryptionService.decrypt(platformConfig.getApiKeyEncrypted());
            keySource = AiProviderConfig.KeySource.PLATFORM;
        } else if (defaultConfig.getApiKey() != null && !defaultConfig.getApiKey().isBlank()) {
            apiKey = defaultConfig.getApiKey();
            keySource = AiProviderConfig.KeySource.PLATFORM;
        }

        if (!isPlatformEnabled(providerCode, scenario)) {
            apiKey = null;
            keySource = AiProviderConfig.KeySource.NONE;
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
                tenantId,
                keySource
        );
    }

    private static boolean hasEncryptedKey(VisibilityProviderConfig config) {
        return config != null && config.getApiKeyEncrypted() != null
                && !config.getApiKeyEncrypted().isBlank();
    }
}
