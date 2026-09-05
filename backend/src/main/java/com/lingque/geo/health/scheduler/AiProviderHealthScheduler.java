package com.lingque.geo.health.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lingque.geo.ai.config.AiProviderConfig;
import com.lingque.geo.ai.config.AiProviderProperties;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.ai.service.AiProviderConfigService;
import com.lingque.geo.visibility.entity.VisibilityProviderConfig;
import com.lingque.geo.visibility.mapper.VisibilityProviderConfigMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * AI Provider 定时连通性探测。
 *
 * <p>每小时对平台启用的 AI 引擎做一次真实连通性测试，
 * 将结果写入 visibility_provider_config 的 last_verified_at / last_error_message，
 * 供「系统健康中心」聚合展示与告警判断。
 */
@Component
public class AiProviderHealthScheduler {

    private static final Logger log = LoggerFactory.getLogger(AiProviderHealthScheduler.class);

    private final AiProviderProperties properties;
    private final AiProviderConfigService configService;
    private final VisibilityProviderConfigMapper dbConfigMapper;

    public AiProviderHealthScheduler(AiProviderProperties properties,
                                     AiProviderConfigService configService,
                                     VisibilityProviderConfigMapper dbConfigMapper) {
        this.properties = properties;
        this.configService = configService;
        this.dbConfigMapper = dbConfigMapper;
    }

    @Scheduled(cron = "0 17 * * * ?")
    public void probeAllProviders() {
        // 仅探测已配置平台级 API Key 的引擎，未配置 Key 的引擎不落探测记录，
        // 避免「系统健康中心」把未配置引擎误判为不可用。
        List<String> codes = properties.getProviders().keySet().stream()
                .filter(code -> configService.isPlatformEnabled(code, AiScenario.VISIBILITY))
                .filter(code -> {
                    AiProviderConfig cfg = configService.resolvePlatform(code, AiScenario.VISIBILITY);
                    return cfg.apiKey() != null && !cfg.apiKey().isBlank();
                })
                .toList();
        for (String code : codes) {
            probe(code);
        }
    }

    /** 应用启动完成后立即探测一次，让「系统健康中心」部署后即刻有 AI 引擎连通性数据。 */
    @EventListener(ApplicationReadyEvent.class)
    public void probeOnStartup() {
        try {
            probeAllProviders();
        } catch (Exception e) {
            log.warn("启动后 AI Provider 探测失败: {}", e.getMessage());
        }
    }

    /** 探测单个引擎并落库结果 */
    private void probe(String code) {
        try {
            AiProviderConfig config = configService.resolvePlatform(code, AiScenario.VISIBILITY);
            String apiKey = config.apiKey();
            if (apiKey == null || apiKey.isBlank()) {
                recordResult(code, null, "未配置平台级 API Key，跳过探测");
                return;
            }
            String baseUrl = normalizeBaseUrl(code, config.baseUrl());
            String model = config.model();
            if (model == null || model.isBlank()) {
                recordResult(code, null, "未配置模型名，跳过探测");
                return;
            }

            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(10000);
            factory.setReadTimeout(10000);
            RestClient client = RestClient.builder()
                    .baseUrl(baseUrl)
                    .requestFactory(factory)
                    .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .build();

            client.post()
                    .uri("chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "model", model,
                            "messages", List.of(Map.of("role", "user", "content", "hi")),
                            "max_tokens", 5))
                    .retrieve()
                    .toBodilessEntity();

            recordResult(code, LocalDateTime.now(), null);
        } catch (org.springframework.web.client.RestClientResponseException e) {
            int status = e.getStatusCode().value();
            String reason = status == 401 || status == 403 ? "API Key 无效或无权访问"
                    : status == 404 ? "接口地址或模型不可用"
                    : status == 429 ? "额度不足或请求过于频繁"
                    : "服务商返回异常(" + status + ")";
            recordResult(code, null, reason);
        } catch (Exception e) {
            recordResult(code, null, "无法连接：" + e.getMessage());
        }
    }

    /** 落库探测结果：更新平台配置（tenant_id=0, user_id=0）的 last_verified_at / last_error_message */
    private void recordResult(String code, LocalDateTime verifiedAt, String errorMessage) {
        try {
            QueryWrapper<VisibilityProviderConfig> wrapper = new QueryWrapper<>();
            wrapper.eq("tenant_id", 0L)
                    .eq("user_id", 0L)
                    .eq("provider", code)
                    .eq("deleted", 0)
                    .last("LIMIT 1");
            VisibilityProviderConfig row = dbConfigMapper.selectOne(wrapper);
            if (row == null) return;
            row.setLastVerifiedAt(verifiedAt);
            row.setLastErrorMessage(errorMessage);
            row.setUpdatedAt(LocalDateTime.now());
            dbConfigMapper.updateById(row);
        } catch (Exception e) {
            log.warn("AI Provider 探测结果落库失败: code={}", code, e);
        }
    }

    private String normalizeBaseUrl(String code, String baseUrl) {
        String url = baseUrl == null ? "" : baseUrl;
        if (url.endsWith("/chat/completions")) {
            url = url.substring(0, url.length() - "/chat/completions".length());
        } else if (url.endsWith("/chat/completions/")) {
            url = url.substring(0, url.length() - "/chat/completions/".length());
        }
        if (!url.endsWith("/")) url = url + "/";
        if (code.equalsIgnoreCase("deepseek") && !url.contains("/v1/")) {
            url = url + "v1/";
        } else if (code.equalsIgnoreCase("qwen") && !url.contains("/compatible-mode/v1/") && !url.contains("/v1/")) {
            url = url + "compatible-mode/v1/";
        }
        return url;
    }
}
