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
                    return ProviderConfigDTO.from(config, properties.getProvider(code),
                            configService.isPlatformEnabled(code, AiScenario.VISIBILITY));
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
                config, properties.getProvider(code),
                configService.isPlatformEnabled(code, AiScenario.VISIBILITY)));
    }

    @PutMapping("/{code}")
    public ApiResponse<ProviderConfigDTO> updateProvider(
            @PathVariable String code,
            @Valid @RequestBody ProviderUpdateRequest request) {

        Long tenantId = tenantGuard.getTenantIdOrNull();
        Long userId = tenantGuard.requireUserId();

        if (tenantGuard.isPlatformAdmin()) {
            throw new BizException("平台管理员请通过「平台 AI 引擎」管理 API Key 配置");
        }
        if (tenantId == null) tenantId = 0L;

        if (request.enabled != null || request.baseUrl != null || request.model != null
                || request.timeoutSeconds != null || request.maxRetries != null
                || request.dailyLimit != null || request.concurrencyLimit != null) {
            throw new BizException("普通用户只能配置自己的 API Key，其余参数由平台管理员统一管理");
        }
        if (request.apiKey == null || request.apiKey.isBlank()) {
            throw new BizException("请输入 API Key");
        }

        // 公司级共享：企业管理员保存的 Key 供同公司所有账号共用（user_id=0）；
        // 普通成员默认保存为个人 Key（个人覆盖优先）。管理员默认共享，可显式切换为个人。
        boolean sharedToCompany = request.sharedToCompany == null
                ? tenantGuard.isTenantAdmin()
                : Boolean.TRUE.equals(request.sharedToCompany);
        if (sharedToCompany && !tenantGuard.isTenantAdmin()) {
            throw new BizException("仅企业管理员可将 API Key 共享给公司成员");
        }
        Long targetUserId = sharedToCompany ? 0L : userId;

        LambdaQueryWrapper<VisibilityProviderConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VisibilityProviderConfig::getTenantId, tenantId)
               .eq(VisibilityProviderConfig::getUserId, targetUserId)
               .eq(VisibilityProviderConfig::getProvider, code)
               .eq(VisibilityProviderConfig::getDeleted, 0);
        
        VisibilityProviderConfig existing = dbConfigMapper.selectOne(wrapper);

        if (existing == null) {
            existing = new VisibilityProviderConfig();
            existing.setTenantId(tenantId);
            existing.setUserId(targetUserId);
            existing.setProvider(code);
            AiProviderConfig platformConfig = configService.resolvePlatform(code, AiScenario.VISIBILITY);
            existing.setModel(platformConfig.model());
            existing.setBaseUrl(platformConfig.baseUrl());
            existing.setTimeoutSeconds(platformConfig.timeoutSeconds());
            existing.setMaxRetries(platformConfig.maxRetries());
            existing.setDailyLimit(platformConfig.dailyLimit());
            existing.setConcurrencyLimit(platformConfig.concurrencyLimit());
            existing.setDeleted(0);
            existing.setCreatedAt(LocalDateTime.now());
        }
        
        existing.setEnabled(true);
        if (request.apiKey != null && !request.apiKey.isBlank()) {
            existing.setApiKeyStatus("configured");
            existing.setApiKeyMasked(maskSecret(request.apiKey));
            existing.setApiKeyEncrypted(secretEncryptionService.encrypt(request.apiKey.trim()));
        }
        existing.setUpdatedAt(LocalDateTime.now());
        
        if (existing.getId() == null) {
            dbConfigMapper.insert(existing);
        } else {
            dbConfigMapper.updateById(existing);
        }

        if (sharedToCompany) {
            // 保存公司级 Key 时清理当前用户的个人覆盖，避免个人旧 Key 仍优先于公司 Key
            LambdaQueryWrapper<VisibilityProviderConfig> personalWrapper = new LambdaQueryWrapper<>();
            personalWrapper.eq(VisibilityProviderConfig::getTenantId, tenantId)
                    .eq(VisibilityProviderConfig::getUserId, userId)
                    .eq(VisibilityProviderConfig::getProvider, code)
                    .eq(VisibilityProviderConfig::getDeleted, 0);
            VisibilityProviderConfig personal = dbConfigMapper.selectOne(personalWrapper);
            if (personal != null) {
                // @TableLogic 字段不能 setDeleted(1)+updateById（会被 MP 忽略），须走 deleteById 逻辑删除
                dbConfigMapper.deleteById(personal.getId());
            }
        }
        
        AiProviderConfig updatedConfig = configService.resolve(tenantId, code, AiScenario.VISIBILITY);
        return ApiResponse.ok(ProviderConfigDTO.from(
                updatedConfig, properties.getProvider(code),
                configService.isPlatformEnabled(code, AiScenario.VISIBILITY)));
    }

    @DeleteMapping("/{code}")
    public ApiResponse<Void> deleteProvider(@PathVariable String code,
            @RequestParam(required = false) Boolean sharedToCompany) {
        Long tenantId = tenantGuard.getTenantIdOrNull();
        if (tenantGuard.isPlatformAdmin()) {
            throw new BizException("平台管理员请通过「平台 AI 引擎」管理 API Key 配置");
        }
        if (tenantId == null) tenantId = 0L;
        Long userId = tenantGuard.requireUserId();

        boolean shared = Boolean.TRUE.equals(sharedToCompany);
        if (shared && !tenantGuard.isTenantAdmin()) {
            throw new BizException("仅企业管理员可删除公司共享 API Key");
        }
        Long targetUserId = shared ? 0L : userId;

        LambdaQueryWrapper<VisibilityProviderConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VisibilityProviderConfig::getTenantId, tenantId)
               .eq(VisibilityProviderConfig::getUserId, targetUserId)
               .eq(VisibilityProviderConfig::getProvider, code);
        
        VisibilityProviderConfig existing = dbConfigMapper.selectOne(wrapper);
        if (existing != null) {
            // @TableLogic 字段不能 setDeleted(1)+updateById（会被 MP 忽略），须走 deleteById 逻辑删除
            dbConfigMapper.deleteById(existing.getId());
        }
        
        return ApiResponse.ok();
    }

    @PostMapping("/{code}/test")
    public ApiResponse<Map<String, Object>> testProvider(
            @PathVariable String code,
            @Valid @RequestBody(required = false) ProviderUpdateRequest request) {
        Long tenantId = tenantGuard.getTenantIdOrNull();
        if (tenantId == null) tenantId = 0L;
        if (!configService.isPlatformEnabled(code, AiScenario.VISIBILITY)) {
            return ApiResponse.ok(testResult(code, false, "CONFIG_DISABLED",
                    "该引擎已被平台管理员停用，请选择其他引擎", 0L, null));
        }
        AiProviderConfig currentConfig = configService.resolve(tenantId, code, AiScenario.VISIBILITY);

        String baseUrl = currentConfig.baseUrl();
        String model = currentConfig.model();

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
            return ApiResponse.ok(testResult(code, false, "KEY_MISSING",
                    "请先输入 API Key，再进行连通性测试", 0L, null));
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

        long startedAt = System.currentTimeMillis();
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

            long latencyMs = System.currentTimeMillis() - startedAt;
            return ApiResponse.ok(testResult(code, true, "CONNECTED",
                    "连接成功，API Key 与平台模型配置均可用", latencyMs, 200));
        } catch (org.springframework.web.client.RestClientResponseException e) {
            String respBody = e.getResponseBodyAsString();
            String errorMsg = extractErrorMessage(respBody, e.getMessage());
            int status = e.getStatusCode().value();
            String resultCode = status == 401 || status == 403 ? "KEY_INVALID"
                    : status == 404 ? "ENDPOINT_OR_MODEL_INVALID"
                    : status == 429 ? "QUOTA_LIMITED" : "PROVIDER_ERROR";
            String guidance = switch (resultCode) {
                case "KEY_INVALID" -> "API Key 无效或无权访问当前模型";
                case "ENDPOINT_OR_MODEL_INVALID" -> "平台配置的接口地址或模型不可用，请联系管理员";
                case "QUOTA_LIMITED" -> "API 额度不足或请求过于频繁，请检查厂商账户";
                default -> "服务商返回异常：" + errorMsg;
            };
            return ApiResponse.ok(testResult(code, false, resultCode, guidance,
                    System.currentTimeMillis() - startedAt, status));
        } catch (Exception e) {
            return ApiResponse.ok(testResult(code, false, "NETWORK_ERROR",
                    "无法连接 AI 服务，请稍后重试；若持续失败请联系管理员检查网络与接口地址",
                    System.currentTimeMillis() - startedAt, null));
        }
    }

    private Map<String, Object> testResult(String code, boolean available, String resultCode,
                                           String message, long latencyMs, Integer httpStatus) {
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("code", code);
        result.put("available", available);
        result.put("resultCode", resultCode);
        result.put("message", message);
        result.put("latencyMs", latencyMs);
        result.put("testedAt", LocalDateTime.now().toString());
        if (httpStatus != null) result.put("httpStatus", httpStatus);
        return result;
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
        Integer concurrencyLimit,
        String keySource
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
                config.concurrencyLimit(),
                config.keySource() == null ? null : config.keySource().name()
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
        @Min(1) @Max(50) Integer concurrencyLimit,
        Boolean sharedToCompany
    ) {}
}
