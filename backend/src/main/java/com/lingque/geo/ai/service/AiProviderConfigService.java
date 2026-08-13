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
 * <p>非敏感调用参数由平台管理员统一配置，用户记录只提供自己的 API Key。
 * 优先级：平台全局配置 > 环境变量默认配置；用户 API Key > 系统后台 Key。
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
     * Key 优先级：用户个人 Key > 公司共享 Key（同企业所有账号共用）> 平台兜底 Key > 环境变量 Key（仅后台任务）。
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

        VisibilityProviderConfig platformConfig = findPlatformConfig(providerCode, scenario);
        VisibilityProviderConfig userCredential = findUserCredential(tenantId, providerCode, scenario);
        VisibilityProviderConfig companyCredential = findCompanyCredential(tenantId, providerCode, scenario);

        return merge(defaultConfig, platformConfig, userCredential, companyCredential,
                providerCode, scenario, tenantId);
    }

    /**
     * 获取某场景下所有可用的 Provider 配置列表。
     *
     * <p>基于环境变量配置中的 provider 列表解析，不依赖 Provider 注册表，避免循环依赖。
     */
    public List<AiProviderConfig> resolveAvailable(Long tenantId, AiScenario scenario) {
        return properties.getProviders().keySet().stream()
                .filter(code -> isPlatformEnabled(code, scenario))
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
        // 平台全局配置行（tenant_id=0, user_id=0）对所有租户共享可见；
        // 若登录用户查询，多租户拦截器会自动追加 tenant_id=当前租户 导致平台行被隐藏，
        // 因此这里临时忽略租户隔离以读取平台行，并在 finally 中清理线程上下文。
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
        Long effectiveTenantId = tenantId != null ? tenantId : 0L;
        QueryWrapper<VisibilityProviderConfig> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .eq("tenant_id", effectiveTenantId)
                .eq("provider", providerCode)
                .eq("deleted", 0);
        applyScenario(wrapper, scenario);
        wrapper.orderByDesc("scenario").orderByDesc("updated_at").last("LIMIT 1");
        return dbConfigMapper.selectOne(wrapper);
    }

    /**
     * 公司级共享配置：tenant_id=当前租户、user_id=0，同企业所有账号共用。
     */
    private VisibilityProviderConfig findCompanyCredential(Long tenantId, String providerCode, AiScenario scenario) {
        Long effectiveTenantId = tenantId != null ? tenantId : 0L;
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
        // Authenticated users must explicitly configure their own credential.
        // Environment credentials are retained only for system-owned background work.
        String apiKey = UserContext.getUserId() == null ? defaultConfig.getApiKey() : null;
        AiProviderConfig.KeySource keySource = apiKey != null
                ? AiProviderConfig.KeySource.PLATFORM : AiProviderConfig.KeySource.NONE;
        String model = defaultConfig.getModel();
        Integer timeoutSeconds = defaultConfig.getTimeoutSeconds();
        Integer maxRetries = defaultConfig.getMaxRetries();
        Integer dailyLimit = defaultConfig.getDailyLimit();
        Integer concurrencyLimit = defaultConfig.getConcurrencyLimit();
        BigDecimal costPer1kPrompt = defaultConfig.getCostPer1kPrompt();
        BigDecimal costPer1kCompletion = defaultConfig.getCostPer1kCompletion();

        if (platformConfig != null) {
            if (platformConfig.getBaseUrl() != null) {
                baseUrl = platformConfig.getBaseUrl();
            }
            if (platformConfig.getModel() != null) {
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

        if (hasEncryptedKey(userCredential)) {
            // 用户个人 Key 优先（个人覆盖）
            apiKey = secretEncryptionService.decrypt(userCredential.getApiKeyEncrypted());
            keySource = AiProviderConfig.KeySource.PERSONAL;
        } else if (hasEncryptedKey(companyCredential)) {
            // 公司级共享 Key：同企业所有账号共用，管理员配置一次全员生效
            apiKey = secretEncryptionService.decrypt(companyCredential.getApiKeyEncrypted());
            keySource = AiProviderConfig.KeySource.COMPANY;
        } else if (apiKey == null && hasEncryptedKey(platformConfig)) {
            // 平台级兜底：用户与公司均未配置时，回退使用平台统一配置的 Key，
            // 保证所有租户的 AI 功能开箱即用。
            apiKey = secretEncryptionService.decrypt(platformConfig.getApiKeyEncrypted());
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
