package com.lingque.geo.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.ai.config.AiProviderConfig;
import com.lingque.geo.ai.config.AiProviderProperties;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.ai.service.AiProviderConfigService;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.security.SecretEncryptionService;
import com.lingque.geo.visibility.entity.VisibilityProviderConfig;
import com.lingque.geo.visibility.mapper.VisibilityProviderConfigMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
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
    private final SecretEncryptionService secretEncryptionService;

    public AiProviderController(AiProviderConfigService configService,
                                AiProviderProperties properties,
                                VisibilityProviderConfigMapper dbConfigMapper,
                                TenantGuard tenantGuard,
                                SecretEncryptionService secretEncryptionService) {
        this.configService = configService;
        this.properties = properties;
        this.dbConfigMapper = dbConfigMapper;
        this.tenantGuard = tenantGuard;
        this.secretEncryptionService = secretEncryptionService;
    }

    @GetMapping
    public ApiResponse<List<ProviderConfigDTO>> listProviders() {
        Long tenantId = tenantGuard.getTenantIdOrNull();
        if (tenantId == null) tenantId = 0L;
        Long userId = tenantGuard.requireUserId();
        List<String> allProviderCodes = properties.getProviders().keySet().stream().toList();
        
        final Long finalTenantId = tenantId;
        List<ProviderConfigDTO> result = allProviderCodes.stream()
                .map(code -> {
                    AiProviderConfig config = configService.resolve(finalTenantId, code, AiScenario.VISIBILITY);
                    return ProviderConfigDTO.from(config, properties.getProvider(code), isProviderEnabled(finalTenantId, userId, code, config));
                })
                .toList();
        
        return ApiResponse.ok(result);
    }

    @GetMapping("/{code}")
    public ApiResponse<ProviderConfigDTO> getProvider(@PathVariable String code) {
        Long tenantId = tenantGuard.getTenantIdOrNull();
        if (tenantId == null) tenantId = 0L;
        Long userId = tenantGuard.requireUserId();
        AiProviderConfig config = configService.resolve(tenantId, code, AiScenario.VISIBILITY);
        return ApiResponse.ok(ProviderConfigDTO.from(
                config, properties.getProvider(code), isProviderEnabled(tenantId, userId, code, config)));
    }

    private boolean isProviderEnabled(Long tenantId, Long userId, String code, AiProviderConfig resolved) {
        LambdaQueryWrapper<VisibilityProviderConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VisibilityProviderConfig::getTenantId, tenantId)
               .eq(VisibilityProviderConfig::getUserId, userId)
               .eq(VisibilityProviderConfig::getProvider, code)
               .eq(VisibilityProviderConfig::getDeleted, 0)
               .orderByDesc(VisibilityProviderConfig::getUpdatedAt)
               .last("LIMIT 1");
        VisibilityProviderConfig stored = dbConfigMapper.selectOne(wrapper);
        return stored == null ? resolved.available() : Boolean.TRUE.equals(stored.getEnabled());
    }

    @PutMapping("/{code}")
    public ApiResponse<ProviderConfigDTO> updateProvider(
            @PathVariable String code,
            @Valid @RequestBody ProviderUpdateRequest request) {

        Long tenantId = tenantGuard.getTenantIdOrNull();
        if (tenantId == null) tenantId = 0L;
        Long userId = tenantGuard.requireUserId();
        
        LambdaQueryWrapper<VisibilityProviderConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VisibilityProviderConfig::getTenantId, tenantId)
               .eq(VisibilityProviderConfig::getUserId, userId)
               .eq(VisibilityProviderConfig::getProvider, code)
               .eq(VisibilityProviderConfig::getDeleted, 0);
        
        VisibilityProviderConfig existing = dbConfigMapper.selectOne(wrapper);

        if (Boolean.TRUE.equals(request.enabled)
                && (request.apiKey == null || request.apiKey.isBlank())
                && (existing == null || existing.getApiKeyEncrypted() == null
                    || existing.getApiKeyEncrypted().isBlank())) {
            throw new BizException("请先填写并保存 API Key，再启用该模型");
        }
        
        if (existing == null) {
            existing = new VisibilityProviderConfig();
            existing.setTenantId(tenantId);
            existing.setUserId(userId);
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
            existing.setApiKeyMasked(maskSecret(request.apiKey));
            existing.setApiKeyEncrypted(secretEncryptionService.encrypt(request.apiKey.trim()));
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
        if (request.concurrencyLimit != null) {
            existing.setConcurrencyLimit(request.concurrencyLimit);
        }
        
        existing.setUpdatedAt(LocalDateTime.now());
        
        if (existing.getId() == null) {
            dbConfigMapper.insert(existing);
        } else {
            dbConfigMapper.updateById(existing);
        }
        
        AiProviderConfig updatedConfig = configService.resolve(tenantId, code, AiScenario.VISIBILITY);
        return ApiResponse.ok(ProviderConfigDTO.from(
                updatedConfig, properties.getProvider(code), isProviderEnabled(tenantId, userId, code, updatedConfig)));
    }

    @DeleteMapping("/{code}")
    public ApiResponse<Void> deleteProvider(@PathVariable String code) {
        Long tenantId = tenantGuard.getTenantIdOrNull();
        if (tenantId == null) tenantId = 0L;
        Long userId = tenantGuard.requireUserId();
        
        LambdaQueryWrapper<VisibilityProviderConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VisibilityProviderConfig::getTenantId, tenantId)
               .eq(VisibilityProviderConfig::getUserId, userId)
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
    public ApiResponse<Map<String, Object>> testProvider(
            @PathVariable String code,
            @Valid @RequestBody(required = false) ProviderUpdateRequest request) {
        Long tenantId = tenantGuard.getTenantIdOrNull();
        if (tenantId == null) tenantId = 0L;
        AiProviderConfig currentConfig = configService.resolve(tenantId, code, AiScenario.VISIBILITY);

        String baseUrl = request != null && request.baseUrl != null && !request.baseUrl.isBlank()
                ? request.baseUrl.trim() : currentConfig.baseUrl();
        String model = request != null && request.model != null && !request.model.isBlank()
                ? request.model.trim() : currentConfig.model();

        String apiKey = null;
        if (request != null && request.apiKey != null && !request.apiKey.isBlank()) {
            String inputKey = request.apiKey.trim();
            if (inputKey.startsWith("sk-***") || inputKey.contains("******")) {
                apiKey = currentConfig.apiKey();
            } else {
                apiKey = inputKey;
            }
        } else {
            apiKey = currentConfig.apiKey();
        }

        if (!org.springframework.util.StringUtils.hasText(apiKey)) {
            return ApiResponse.ok(Map.of(
                "code", code,
                "available", false,
                "message", "未配置 API Key，请先输入 API Key"
            ));
        }

        if (!org.springframework.util.StringUtils.hasText(baseUrl)) {
            baseUrl = properties.getProvider(code) != null ? properties.getProvider(code).getBaseUrl() : "";
        }
        if (!org.springframework.util.StringUtils.hasText(model)) {
            model = properties.getProvider(code) != null ? properties.getProvider(code).getModel() : "";
        }

        String normalizedBaseUrl = baseUrl;
        if (normalizedBaseUrl.endsWith("/chat/completions")) {
            normalizedBaseUrl = normalizedBaseUrl.substring(0, normalizedBaseUrl.length() - "/chat/completions".length());
        } else if (normalizedBaseUrl.endsWith("/chat/completions/")) {
            normalizedBaseUrl = normalizedBaseUrl.substring(0, normalizedBaseUrl.length() - "/chat/completions/".length());
        }

        if (!normalizedBaseUrl.endsWith("/")) {
            normalizedBaseUrl = normalizedBaseUrl + "/";
        }

        if (code.equalsIgnoreCase("deepseek") && !normalizedBaseUrl.contains("/v1/")) {
            normalizedBaseUrl = normalizedBaseUrl + "v1/";
        } else if (code.equalsIgnoreCase("qwen") && !normalizedBaseUrl.contains("/compatible-mode/v1/") && !normalizedBaseUrl.contains("/v1/")) {
            normalizedBaseUrl = normalizedBaseUrl + "compatible-mode/v1/";
        }

        try {
            org.springframework.http.client.SimpleClientHttpRequestFactory factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(10000);
            factory.setReadTimeout(10000);

            org.springframework.web.client.RestClient client = org.springframework.web.client.RestClient.builder()
                    .baseUrl(normalizedBaseUrl)
                    .requestFactory(factory)
                    .defaultHeader(org.springframework.http.HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .build();

            Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(Map.of("role", "user", "content", "hi")),
                "max_tokens", 5
            );

            client.post()
                    .uri("chat/completions")
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();

            return ApiResponse.ok(Map.of(
                "code", code,
                "available", true,
                "message", "连通性测试通过，API Key 真实有效！"
            ));
        } catch (org.springframework.web.client.RestClientResponseException e) {
            String respBody = e.getResponseBodyAsString();
            String errorMsg = extractErrorMessage(respBody, e.getMessage());
            return ApiResponse.ok(Map.of(
                "code", code,
                "available", false,
                "message", "API Key 校验失败(" + e.getStatusCode().value() + "): " + errorMsg
            ));
        } catch (Exception e) {
            return ApiResponse.ok(Map.of(
                "code", code,
                "available", false,
                "message", "网络连接异常: " + e.getMessage()
            ));
        }
    }

    private String extractErrorMessage(String body, String fallback) {
        if (body != null && !body.isBlank()) {
            if (body.contains("\"message\"")) {
                try {
                    int idx = body.indexOf("\"message\"");
                    int start = body.indexOf(":", idx) + 1;
                    int end = body.indexOf(",", start);
                    if (end == -1) end = body.indexOf("}", start);
                    if (start > 0 && end > start) {
                        return body.substring(start, end).replace("\"", "").trim();
                    }
                } catch (Exception ignored) {}
            }
            return body.length() > 200 ? body.substring(0, 200) + "..." : body;
        }
        return fallback;
    }

    private String maskSecret(String secret) {
        String trimmed = secret == null ? "" : secret.trim();
        if (trimmed.length() <= 4) return "****";
        return "********" + trimmed.substring(trimmed.length() - 4);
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
        public static ProviderConfigDTO from(
                AiProviderConfig config,
                AiProviderProperties.ProviderConfig props,
                boolean enabled) {
            boolean hasApiKey = config.apiKey() != null && !config.apiKey().isEmpty();
            return new ProviderConfigDTO(
                config.provider(),
                getName(config.provider()),
                getIcon(config.provider()),
                enabled,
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
        @Size(max = 500) String baseUrl,
        @Size(max = 200) String model,
        @Size(max = 1000) String apiKey,
        @Min(10) @Max(300) Integer timeoutSeconds,
        @Min(0) @Max(5) Integer maxRetries,
        @Min(0) @Max(1000000) Integer dailyLimit,
        @Min(1) @Max(50) Integer concurrencyLimit
    ) {}
}
