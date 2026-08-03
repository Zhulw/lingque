package com.lingque.geo.ai.image;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.config.AiProviderProperties;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.ai.service.AiProviderConfigService;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.file.dto.FileResponse;
import com.lingque.geo.file.service.FileService;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * 文生图服务：基于阿里云百炼（DashScope）通义万相实现。
 *
 * <p>调用异步文生图接口提交任务，轮询任务状态，下载生成的图片并保存到系统文件存储，
 * 返回可在前端直接访问的文件 URL。
 */
@Service
public class ImageGenerationService {

    private static final Logger logger = LoggerFactory.getLogger(ImageGenerationService.class);

    private static final String SYNTHESIS_PATH = "/api/v1/services/aigc/text2image/image-synthesis";
    private static final String TASK_PATH = "/api/v1/tasks/";

    private final RestClient.Builder restClientBuilder;
    private final ObjectMapper objectMapper;
    private final FileService fileService;
    private final AiProviderProperties providerProperties;

    @Value("${lingque.ai.image.base-url:https://dashscope.aliyuncs.com}")
    private String baseUrl;

    @Value("${lingque.ai.image.api-key:}")
    private String apiKey;

    @Value("${lingque.ai.image.model:wanx2.1-t2i-turbo}")
    private String model;

    @Value("${lingque.ai.image.timeout-seconds:180}")
    private int timeoutSeconds;

    @Value("${lingque.ai.image.poll-interval-ms:3000}")
    private long pollIntervalMs;

    /** 允许的图片尺寸，避免用户传入非法值 */
    private static final List<String> ALLOWED_SIZES = List.of(
            "1024*1024", "720*1280", "1280*720", "576*1024", "1024*576"
    );

    private final AiProviderConfigService aiProviderConfigService;

    public ImageGenerationService(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            FileService fileService,
            AiProviderProperties providerProperties,
            com.lingque.geo.ai.service.AiProviderConfigService aiProviderConfigService) {
        this.restClientBuilder = restClientBuilder;
        this.objectMapper = objectMapper;
        this.fileService = fileService;
        this.providerProperties = providerProperties;
        this.aiProviderConfigService = aiProviderConfigService;
    }

    /**
     * 生成一张图片并保存到系统存储，返回可直接访问的图片 URL。
     *
     * @param prompt      文生图提示词（中文描述画面内容）
     * @param size        图片尺寸，如 1024*1024
     * @param originalName 保存文件名（不含扩展名），用于文件管理展示
     */
    public String generateImage(String prompt, String size, String originalName) {
        if (!StringUtils.hasText(prompt)) {
            throw new BizException("图片生成提示词不能为空");
        }
        String effectiveKey = resolveApiKey();
        if (!StringUtils.hasText(effectiveKey)) {
            throw new BizException("文生图功能未配置：缺少 API Key（请配置 WANX_API_KEY 或 QWEN_API_KEY）");
        }

        String normalizedSize = normalizeSize(size);
        RestClient client = buildClient(effectiveKey);

        // 1. 提交异步文生图任务
        String taskId;
        try {
            taskId = submitTask(client, prompt, normalizedSize);
        } catch (RestClientResponseException e) {
            throw new BizException("文生图任务提交失败: " + e.getResponseBodyAsString());
        } catch (Exception e) {
            throw new BizException("文生图任务提交失败: " + e.getMessage());
        }

        // 2. 轮询任务状态，直到成功或失败
        String remoteImageUrl = pollTask(client, taskId);
        if (!StringUtils.hasText(remoteImageUrl)) {
            throw new BizException("文生图任务未返回图片结果");
        }

        // 3. 下载图片并保存到系统文件存储
        // 注意：通义万相返回的是 OSS 私有签名 URL，下载时不能携带 Authorization 头，
        // 否则 OSS 签名校验会因多余请求头而失败（403 SignatureDoesNotMatch）。
        try {
            byte[] imageBytes = downloadRemoteImage(remoteImageUrl);
            String baseName = StringUtils.hasText(originalName)
                    ? originalName.replaceAll("[\\\\/:*?\"<>|]", "_")
                    : "ai-generated-image";
            String saveName = baseName + "-" + System.currentTimeMillis() + ".png";
            FileResponse saved = fileService.storeImage(imageBytes, saveName);
            logger.info("文生图完成并保存: fileId={}, size={}", saved.id(), saved.fileSize());
            return saved.fileUrl();
        } catch (Exception e) {
            throw new BizException("文生图结果保存失败: " + e.getMessage());
        }
    }

    /**
     * 下载远程图片字节流。
     *
     * <p>通义万相返回的 OSS 私有签名 URL 包含 {@code %2B}/{@code %3D} 等转义字符，
     * 若经 RestClient/URI 组件解析可能被二次编码导致签名失效（403 SignatureDoesNotMatch）。
     * 因此这里直接使用 {@link java.net.HttpURLConnection} 原样发起 GET，不做任何 URL 重写。
     */
    private byte[] downloadRemoteImage(String remoteImageUrl) {
        java.net.HttpURLConnection conn = null;
        try {
            java.net.URL url = new java.net.URL(remoteImageUrl);
            conn = (java.net.HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(timeoutSeconds * 1000);
            conn.setInstanceFollowRedirects(true);
            try (java.io.InputStream in = conn.getInputStream()) {
                return in.readAllBytes();
            } finally {
                conn.disconnect();
            }
        } catch (java.io.IOException e) {
            throw new RuntimeException("下载远程图片失败", e);
        }
    }

    private String submitTask(RestClient client, String prompt, String size) {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", resolveModel());
        requestBody.put("input", Map.of("prompt", prompt));
        requestBody.put("parameters", Map.of("size", size, "n", 1));

        @SuppressWarnings("unchecked")
        Map<String, Object> submit = client.post()
                .uri(SYNTHESIS_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-DashScope-Async", "enable")
                .body(requestBody)
                .retrieve()
                .body(Map.class);
        return extractTaskId(submit);
    }

    private String pollTask(RestClient client, String taskId) {
        long deadline = System.currentTimeMillis() + (long) timeoutSeconds * 1000;
        while (System.currentTimeMillis() < deadline) {
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> task = client.get()
                        .uri(TASK_PATH + taskId)
                        .retrieve()
                        .body(Map.class);

                Map<String, Object> output = asMap(task, "output");
                String status = output == null ? null : String.valueOf(output.get("task_status"));
                if ("SUCCEEDED".equals(status)) {
                    Object resultsObj = output.get("results");
                    if (resultsObj instanceof List<?> results && !results.isEmpty()) {
                        Object first = results.get(0);
                        if (first instanceof Map<?, ?> result && result.get("url") != null) {
                            return String.valueOf(result.get("url"));
                        }
                    }
                    return null;
                }
                if ("FAILED".equals(status) || "CANCELED".equals(status)) {
                    String message = output == null ? "" : String.valueOf(output.get("message"));
                    throw new BizException("文生图任务失败: " + message);
                }
            } catch (BizException e) {
                throw e;
            } catch (Exception e) {
                logger.warn("查询文生图任务状态异常: {}", e.getMessage());
            }
            try {
                Thread.sleep(pollIntervalMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BizException("文生图任务轮询被中断");
            }
        }
        throw new BizException("文生图任务超时（" + timeoutSeconds + "s）");
    }

    @SuppressWarnings("unchecked")
    private String extractTaskId(Map<String, Object> response) {
        Map<String, Object> output = asMap(response, "output");
        if (output != null && output.get("task_id") != null) {
            return String.valueOf(output.get("task_id"));
        }
        if (output != null && output.get("results") instanceof List<?> results && !results.isEmpty()) {
            Object first = results.get(0);
            if (first instanceof Map<?, ?> result && result.get("url") != null) {
                // 同步模式直接返回图片 URL，包装为已完成任务
                return String.valueOf(result.get("url"));
            }
        }
        throw new BizException("文生图响应缺少任务 ID");
    }

    private Map<String, Object> asMap(Map<String, Object> source, String key) {
        if (source == null) {
            return null;
        }
        Object value = source.get(key);
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((k, v) -> result.put(String.valueOf(k), v));
            return result;
        }
        return null;
    }

    private String resolveApiKey() {
        if (StringUtils.hasText(apiKey)) {
            return apiKey.trim();
        }
        try {
            var qwenConfig = aiProviderConfigService.resolve(null, "qwen", AiScenario.CONTENT_GENERATION);
            if (qwenConfig != null && StringUtils.hasText(qwenConfig.apiKey())) {
                return qwenConfig.apiKey().trim();
            }
        } catch (Exception e) {
            logger.warn("从 DB 获取 Qwen API Key 异常: {}", e.getMessage());
        }
        // 回退到通义千问（DashScope 同款 key）
        String qwenKey = providerProperties.getProvider("qwen").getApiKey();
        return StringUtils.hasText(qwenKey) ? qwenKey.trim() : "";
    }

    private String resolveModel() {
        return StringUtils.hasText(model) ? model.trim() : "wanx2.1-t2i-turbo";
    }

    private String normalizeSize(String size) {
        String candidate = StringUtils.hasText(size) ? size.trim() : "1024*1024";
        return ALLOWED_SIZES.contains(candidate) ? candidate : "1024*1024";
    }

    private RestClient buildClient(String apiKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(30));
        factory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
        return restClientBuilder.clone()
                .baseUrl(StringUtils.hasText(baseUrl) ? baseUrl : "https://dashscope.aliyuncs.com")
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .build();
    }
}
