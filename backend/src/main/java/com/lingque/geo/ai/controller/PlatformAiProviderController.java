package com.lingque.geo.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.ai.config.AiProviderConfig;
import com.lingque.geo.ai.config.AiProviderProperties;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.ai.service.AiProviderConfigService;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.visibility.entity.VisibilityProviderConfig;
import com.lingque.geo.visibility.mapper.VisibilityProviderConfigMapper;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 平台管理员统一维护 AI 引擎的非敏感调用参数。 */
@RestController
@RequestMapping("/platform/ai-providers")
public class PlatformAiProviderController {

    private final AiProviderConfigService configService;
    private final AiProviderProperties properties;
    private final VisibilityProviderConfigMapper mapper;
    private final TenantGuard tenantGuard;

    public PlatformAiProviderController(AiProviderConfigService configService,
                                        AiProviderProperties properties,
                                        VisibilityProviderConfigMapper mapper,
                                        TenantGuard tenantGuard) {
        this.configService = configService;
        this.properties = properties;
        this.mapper = mapper;
        this.tenantGuard = tenantGuard;
    }

    @GetMapping
    public ApiResponse<List<AiProviderController.ProviderConfigDTO>> list() {
        tenantGuard.requirePlatformAdmin();
        return ApiResponse.ok(properties.getProviders().keySet().stream().map(code -> {
            AiProviderConfig config = configService.resolvePlatform(code, AiScenario.VISIBILITY);
            return AiProviderController.ProviderConfigDTO.from(config, properties.getProvider(code),
                    configService.isPlatformEnabled(code, AiScenario.VISIBILITY));
        }).toList());
    }

    @PutMapping("/{code}")
    public ApiResponse<AiProviderController.ProviderConfigDTO> update(
            @PathVariable String code,
            @Valid @RequestBody AiProviderController.ProviderUpdateRequest request) {
        tenantGuard.requirePlatformAdmin();
        if (!properties.getProviders().containsKey(code)) {
            throw new BizException("不支持的 AI 引擎：" + code);
        }
        if (request.apiKey() != null) {
            throw new BizException("平台配置不保存用户 API Key");
        }

        VisibilityProviderConfig entity = find(code);
        AiProviderConfig current = configService.resolvePlatform(code, AiScenario.VISIBILITY);
        if (entity == null) {
            entity = new VisibilityProviderConfig();
            entity.setTenantId(0L);
            entity.setUserId(0L);
            entity.setProvider(code);
            entity.setScenario(null);
            entity.setApiKeyStatus("not_configured");
            entity.setModel(current.model());
            entity.setBaseUrl(current.baseUrl());
            entity.setTimeoutSeconds(current.timeoutSeconds());
            entity.setMaxRetries(current.maxRetries());
            entity.setDailyLimit(current.dailyLimit());
            entity.setConcurrencyLimit(current.concurrencyLimit());
            entity.setEnabled(true);
            entity.setDeleted(0);
            entity.setCreatedAt(LocalDateTime.now());
        }

        if (request.enabled() != null) entity.setEnabled(request.enabled());
        if (request.baseUrl() != null && !request.baseUrl().isBlank()) entity.setBaseUrl(request.baseUrl().trim());
        if (request.model() != null && !request.model().isBlank()) entity.setModel(request.model().trim());
        if (request.timeoutSeconds() != null) entity.setTimeoutSeconds(request.timeoutSeconds());
        if (request.maxRetries() != null) entity.setMaxRetries(request.maxRetries());
        if (request.dailyLimit() != null) entity.setDailyLimit(request.dailyLimit());
        if (request.concurrencyLimit() != null) entity.setConcurrencyLimit(request.concurrencyLimit());
        validate(entity);
        entity.setUpdatedAt(LocalDateTime.now());
        if (entity.getId() == null) mapper.insert(entity); else mapper.updateById(entity);

        AiProviderConfig updated = configService.resolvePlatform(code, AiScenario.VISIBILITY);
        return ApiResponse.ok(AiProviderController.ProviderConfigDTO.from(updated, properties.getProvider(code),
                configService.isPlatformEnabled(code, AiScenario.VISIBILITY)));
    }

    private VisibilityProviderConfig find(String code) {
        return mapper.selectOne(new LambdaQueryWrapper<VisibilityProviderConfig>()
                .eq(VisibilityProviderConfig::getTenantId, 0L)
                .eq(VisibilityProviderConfig::getUserId, 0L)
                .eq(VisibilityProviderConfig::getProvider, code)
                .eq(VisibilityProviderConfig::getDeleted, 0)
                .isNull(VisibilityProviderConfig::getScenario)
                .orderByDesc(VisibilityProviderConfig::getUpdatedAt)
                .last("LIMIT 1"));
    }

    private void validate(VisibilityProviderConfig entity) {
        if (entity.getBaseUrl() == null || entity.getBaseUrl().isBlank()) {
            throw new BizException("Base URL 不能为空");
        }
        if (!entity.getBaseUrl().startsWith("https://") && !entity.getBaseUrl().startsWith("http://")) {
            throw new BizException("Base URL 必须以 http:// 或 https:// 开头");
        }
        if (entity.getModel() == null || entity.getModel().isBlank()) {
            throw new BizException("模型名称不能为空");
        }
    }
}
