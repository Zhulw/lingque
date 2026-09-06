package com.lingque.geo.ai.provider.openai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.config.AiProviderConfig;
import com.lingque.geo.ai.exception.AiException;
import com.lingque.geo.ai.model.AiChatMessage;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * OpenAI 兼容协议 Provider 基类。
 *
 * <p>支持 DeepSeek、Kimi、Qwen、Doubao、Baidu、Hunyuan 等遵循 OpenAI API 格式的厂商。
 */
public abstract class OpenAiCompatibleProvider {

    private final ObjectMapper objectMapper;
    private final RestClient.Builder restClientBuilder;

    protected OpenAiCompatibleProvider(ObjectMapper objectMapper, RestClient.Builder restClientBuilder) {
        this.objectMapper = objectMapper;
        this.restClientBuilder = restClientBuilder;
    }

    /**
     * 执行 OpenAI 兼容协议的 chat/completions 调用。
     */
    protected AiChatResponse doChat(AiProviderConfig config, AiChatRequest request) {
        validateConfig(config);

        RestClient client = buildClient(config);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", config.model());

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", request.systemPrompt()));
        for (AiChatMessage msg : request.messages()) {
            messages.add(Map.of("role", msg.role(), "content", msg.content()));
        }
        messages.add(Map.of("role", "user", "content", request.userPrompt()));
        body.put("messages", messages);
        body.put("temperature", request.params().getOrDefault("temperature", 0.2));
        body.put("stream", false);

        Object maxTokens = request.params().get("max_tokens");
        if (maxTokens instanceof Number number && number.intValue() > 0) {
            body.put("max_tokens", number.intValue());
        } else if (config.timeoutSeconds() != null && config.timeoutSeconds() > 0) {
            // 默认不设置 max_tokens，由厂商决定
        }

        Object responseFormat = request.params().get("response_format");
        if (responseFormat != null) {
            body.put("response_format", responseFormat);
        }

        long start = System.currentTimeMillis();
        try {
            // 部分兼容 OpenAI 协议的厂商（豆包、通义等）会把 JSON 响应的
            // Content-Type 标为 application/octet-stream。直接读取响应流，完全
            // 绕过 HttpMessageConverter，避免正常响应被误判为无法转换。
            RawProviderResponse rawResponse = client.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .exchange((httpRequest, httpResponse) -> new RawProviderResponse(
                            httpResponse.getStatusCode().value(),
                            httpResponse.getBody().readAllBytes()
                    ));

            byte[] rawBody = rawResponse == null ? null : rawResponse.body();
            if (rawResponse != null && rawResponse.statusCode() >= 400) {
                throw new AiException(
                        config.provider() + " 请求失败: " + extractProviderError(rawBody),
                        config.provider(),
                        request.scenario(),
                        rawResponse.statusCode(),
                        isRetryableStatus(rawResponse.statusCode()),
                        System.currentTimeMillis() - start
                );
            }

            if (rawBody == null || rawBody.length == 0) {
                throw new AiException(
                        config.provider() + " 返回空响应",
                        config.provider(),
                        request.scenario(),
                        null,
                        true,
                        System.currentTimeMillis() - start
                );
            }

            String rawJson = new String(rawBody, StandardCharsets.UTF_8)
                    .replaceFirst("^\\uFEFF", "")
                    .trim();
            Map<String, Object> response = objectMapper.readValue(
                    rawJson,
                    new TypeReference<Map<String, Object>>() {}
            );
            
            long durationMs = System.currentTimeMillis() - start;
            return new AiChatResponse(
                    config.provider(),
                    config.model(),
                    extractAnswer(response),
                    extractUsage(response, "prompt_tokens"),
                    extractUsage(response, "completion_tokens"),
                    extractUsage(response, "total_tokens"),
                    durationMs,
                    toJson(response),
                    false
            );
        } catch (AiException e) {
            throw e;
        } catch (RestClientResponseException e) {
            long durationMs = System.currentTimeMillis() - start;
            throw new AiException(
                    config.provider() + " 请求失败: " + e.getResponseBodyAsString(),
                    e,
                    config.provider(),
                    request.scenario(),
                    e.getStatusCode().value(),
                    isRetryableStatus(e.getStatusCode().value()),
                    durationMs
            );
        } catch (ResourceAccessException e) {
            long durationMs = System.currentTimeMillis() - start;
            throw new AiException(
                    config.provider() + " 连接超时或网络异常",
                    e,
                    config.provider(),
                    request.scenario(),
                    null,
                    true,
                    durationMs
            );
        } catch (Exception e) {
            long durationMs = System.currentTimeMillis() - start;
            throw new AiException(
                    config.provider() + " 调用异常: " + e.getMessage(),
                    e,
                    config.provider(),
                    request.scenario(),
                    null,
                    false,
                    durationMs
            );
        }
    }

    private void validateConfig(AiProviderConfig config) {
        if (!config.available()) {
            throw new AiException(
                    config.provider() + " 配置不完整（baseUrl/apiKey/model 缺失）",
                    config.provider(),
                    config.scenario(),
                    null,
                    false,
                    0L
            );
        }
    }

    private RestClient buildClient(AiProviderConfig config) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeoutMillis = config.timeoutSeconds() == null || config.timeoutSeconds() <= 0
                ? 60000
                : config.timeoutSeconds() * 1000;
        factory.setConnectTimeout(timeoutMillis);
        factory.setReadTimeout(timeoutMillis);

        return restClientBuilder.clone()
                .baseUrl(config.baseUrl())
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + config.apiKey())
                .build();
    }

    private boolean isRetryableStatus(int statusCode) {
        return statusCode == 429 || statusCode == 502 || statusCode == 503 || statusCode == 504;
    }

    private String extractAnswer(Map<String, Object> response) {
        if (response == null) {
            return "";
        }
        Object choicesObj = response.get("choices");
        if (!(choicesObj instanceof List<?> choices) || choices.isEmpty()) {
            return "";
        }
        Object firstObj = choices.get(0);
        if (!(firstObj instanceof Map<?, ?> first)) {
            return "";
        }
        Object messageObj = first.get("message");
        if (!(messageObj instanceof Map<?, ?> message)) {
            return "";
        }
        Object content = message.get("content");
        return content == null ? "" : String.valueOf(content);
    }

    private Integer extractUsage(Map<String, Object> response, String key) {
        if (response == null) {
            return null;
        }
        Object usageObj = response.get("usage");
        if (!(usageObj instanceof Map<?, ?> usage)) {
            return null;
        }
        Object value = usage.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        return null;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private String extractProviderError(byte[] rawBody) {
        if (rawBody == null || rawBody.length == 0) {
            return "服务端未返回错误详情";
        }
        String raw = new String(rawBody, StandardCharsets.UTF_8).trim();
        try {
            var root = objectMapper.readTree(raw);
            var errorMessage = root.path("error").path("message");
            if (errorMessage.isTextual() && !errorMessage.asText().isBlank()) {
                return errorMessage.asText();
            }
            var message = root.path("message");
            if (message.isTextual() && !message.asText().isBlank()) {
                return message.asText();
            }
        } catch (Exception ignored) {
            // 非 JSON 错误页：使用截断后的纯文本，避免把整页 HTML 写入业务记录。
        }
        String compact = raw.replaceAll("\\s+", " ");
        return compact.length() <= 300 ? compact : compact.substring(0, 300) + "...";
    }

    private record RawProviderResponse(int statusCode, byte[] body) {
    }
}
