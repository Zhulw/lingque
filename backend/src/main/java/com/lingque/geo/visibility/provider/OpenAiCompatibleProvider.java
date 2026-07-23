package com.lingque.geo.visibility.provider;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.visibility.dto.AiChatRequest;
import com.lingque.geo.visibility.dto.AiChatResult;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public abstract class OpenAiCompatibleProvider implements AiProvider {

    private final ObjectMapper objectMapper;

    protected OpenAiCompatibleProvider(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    protected AiChatResult doChat(
            String providerCode,
            String baseUrl,
            String apiKey,
            String model,
            Integer maxTokens,
            AiChatRequest request
    ) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(providerCode + " API Key 未配置");
        }

        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalStateException(providerCode + " Base URL 未配置");
        }

        if (model == null || model.isBlank()) {
            throw new IllegalStateException(providerCode + " Model 未配置");
        }

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10000);
        factory.setReadTimeout(60000);

        RestClient client = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .requestFactory(factory)
                .build();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", List.of(
                Map.of("role", "system", "content", request.systemPrompt()),
                Map.of("role", "user", "content", request.userPrompt())
        ));
        body.put("temperature", 0.2);
        body.put("stream", false);

        if (maxTokens != null && maxTokens > 0) {
            body.put("max_tokens", maxTokens);
        }

        long start = System.currentTimeMillis();

        Map<String, Object> response = client.post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });

        long durationMs = System.currentTimeMillis() - start;

        return new AiChatResult(
                providerCode,
                model,
                extractAnswer(response),
                extractUsage(response, "prompt_tokens"),
                extractUsage(response, "completion_tokens"),
                extractUsage(response, "total_tokens"),
                durationMs,
                toJson(response)
        );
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
}
