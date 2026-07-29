package com.lingque.geo.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.ai.config.AiProviderConfig;
import com.lingque.geo.ai.config.AiProviderProperties;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.ai.service.AiProviderConfigService;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.visibility.entity.VisibilityProviderConfig;
import com.lingque.geo.visibility.mapper.VisibilityProviderConfigMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/ai-providers")
public class AiProviderController {

    private final AiProviderConfigService configService;
    private final AiProviderProperties properties;
    private final VisibilityProviderConfigMapper dbConfigMapper;
    private final TenantGuard tenantGuard;

    public AiProviderController(AiProviderConfigService configService,
                                AiProviderProperties properties,
                                VisibilityProviderConfigMapper dbConfigMapper,
                                TenantGuard tenantGuard) {
        this.configService = configService;
        this.properties = properties;
        this.dbConfigMapper = dbConfigMapper;
        this.tenantGuard = tenantGuard;
    }

    @GetMapping
    public ApiResponse<List<ProviderConfigDTO>> listProviders() {
        Long tenantId = tenantGuard.requireTenantId();
        List<String> allProviderCodes = properties.getProviders().keySet().stream().toList();
        
        List<ProviderConfigDTO> result = allProviderCodes.stream()
                .map(code -> {
                    AiProviderConfig config = configService.resolve(tenantId, code, AiScenario.VISIBILITY);
                    return ProviderConfigDTO.from(config, properties.getProvider(code));
                })
                .toList();
        
        return ApiResponse.ok(result);
    }

    @GetMapping("/{code}")
    public ApiResponse<ProviderConfigDTO> getProvider(@PathVariable String code) {
        Long tenantId = tenantGuard.requireTenantId();
        AiProviderConfig config = configService.resolve(tenantId, code, AiScenario.VISIBILITY);
        return ApiResponse.ok(ProviderConfigDTO.from(config, properties.getProvider(code)));
    }

    @PutMapping("/{code}")
    public ApiResponse<ProviderConfigDTO> updateProvider(
            @PathVariable String code,
            @RequestBody ProviderUpdateRequest request) {
        
        Long tenantId = tenantGuard.requireTenantId();
        
        LambdaQueryWrapper<VisibilityProviderConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VisibilityProviderConfig::getTenantId, tenantId)
               .eq(VisibilityProviderConfig::getProvider, code)
               .eq(VisibilityProviderConfig::getDeleted, 0);
        
        VisibilityProviderConfig existing = dbConfigMapper.selectOne(wrapper);
        
        if (existing == null) {
            existing = new VisibilityProviderConfig();
            existing.setTenantId(tenantId);
            existing.setProvider(code);
            existing.setDeleted(0);
            existing.setCreatedAt(LocalDateTime.now());
        }
        
        if (request.enabled != null) {
            existing.setEnabled(request.enabled);
        }
        if (request.baseUrl != null && !request.baseUrl.isBlank()) {
            existing.setBaseUrl(request.baseUrl);
        }
        if (request.model != null && !request.model.isBlank()) {
            existing.setModel(request.model);
        }
        if (request.apiKey != null && !request.apiKey.isBlank()) {
            existing.setApiKeyStatus("configured");
            existing.setApiKeyMasked("sk-********");
            existing.setApiKeyEncrypted(request.apiKey);
        }
        if (request.timeoutSeconds != null) {
            existing.setTimeoutSeconds(request.timeoutSeconds);
        }
        if (request.maxRetries != null) {
            existing.setMaxRetries(request.maxRetries);
        }
        if (request.dailyLimit != null) {
            existing.setDailyLimit(request.dailyLimit);
        }
        
        existing.setUpdatedAt(LocalDateTime.now());
        
        if (existing.getId() == null) {
            dbConfigMapper.insert(existing);
        } else {
            dbConfigMapper.updateById(existing);
        }
        
        AiProviderConfig updatedConfig = configService.resolve(tenantId, code, AiScenario.VISIBILITY);
        return ApiResponse.ok(ProviderConfigDTO.from(updatedConfig, properties.getProvider(code)));
    }

    @DeleteMapping("/{code}")
    public ApiResponse<Void> deleteProvider(@PathVariable String code) {
        Long tenantId = tenantGuard.requireTenantId();
        
        LambdaQueryWrapper<VisibilityProviderConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VisibilityProviderConfig::getTenantId, tenantId)
               .eq(VisibilityProviderConfig::getProvider, code);
        
        VisibilityProviderConfig existing = dbConfigMapper.selectOne(wrapper);
        if (existing != null) {
            existing.setDeleted(1);
            existing.setUpdatedAt(LocalDateTime.now());
            dbConfigMapper.updateById(existing);
        }
        
        return ApiResponse.ok();
    }

    @PostMapping("/{code}/test")
    public ApiResponse<Map<String, Object>> testProvider(@PathVariable String code) {
        Long tenantId = tenantGuard.requireTenantId();
        AiProviderConfig config = configService.resolve(tenantId, code, AiScenario.VISIBILITY);
        
        return ApiResponse.ok(Map.of(
            "code", code,
            "available", config.available(),
            "apiKeyConfigured", config.apiKey() != null && !config.apiKey().isEmpty()
        ));
    }

    public record ProviderConfigDTO(
        String code,
        String name,
        String icon,
        Boolean enabled,
        String baseUrl,
        String model,
        String apiKeyStatus,
        Integer timeoutSeconds,
        Integer maxRetries,
        Integer dailyLimit,
        Integer concurrencyLimit
    ) {
        public static ProviderConfigDTO from(AiProviderConfig config, AiProviderProperties.ProviderConfig props) {
            boolean hasApiKey = config.apiKey() != null && !config.apiKey().isEmpty();
            return new ProviderConfigDTO(
                config.provider(),
                getName(config.provider()),
                getIcon(config.provider()),
                hasApiKey,
                config.baseUrl(),
                config.model(),
                hasApiKey ? "configured" : "not_configured",
                config.timeoutSeconds(),
                config.maxRetries(),
                config.dailyLimit(),
                config.concurrencyLimit()
            );
        }

        private static String getName(String code) {
            return switch (code.toLowerCase()) {
                case "chatgpt" -> "ChatGPT";
                case "claude" -> "Claude";
                case "perplexity" -> "Perplexity";
                case "gemini" -> "Gemini";
                case "deepseek" -> "DeepSeek";
                case "doubao" -> "豆包";
                case "kimi" -> "Kimi";
                case "hunyuan" -> "文心一言";
                case "qwen" -> "Qwen";
                case "baidu" -> "百度AI";
                default -> code;
            };
        }

        private static String getIcon(String code) {
            return switch (code.toLowerCase()) {
                case "chatgpt" -> "🟢";
                case "claude" -> "🔵";
                case "perplexity" -> "🔍";
                case "gemini" -> "🟡";
                case "deepseek" -> "🟣";
                case "doubao" -> "🔴";
                case "kimi" -> "🟠";
                case "hunyuan" -> "🔘";
                case "qwen" -> "⚪";
                case "baidu" -> "🔷";
                default -> "📦";
            };
        }
    }

    public record ProviderUpdateRequest(
        Boolean enabled,
        String baseUrl,
        String model,
        String apiKey,
        Integer timeoutSeconds,
        Integer maxRetries,
        Integer dailyLimit
    ) {}
}
