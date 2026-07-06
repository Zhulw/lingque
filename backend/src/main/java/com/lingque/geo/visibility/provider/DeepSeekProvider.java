package com.lingque.geo.visibility.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.visibility.dto.AiChatRequest;
import com.lingque.geo.visibility.dto.AiChatResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DeepSeekProvider extends OpenAiCompatibleProvider {

    @Value("${DEEPSEEK_BASE_URL:https://api.deepseek.com}")
    private String baseUrl;

    @Value("${DEEPSEEK_API_KEY:}")
    private String apiKey;

    @Value("${DEEPSEEK_MODEL:deepseek-v4-flash}")
    private String model;

    @Value("${DEEPSEEK_MAX_TOKENS:4096}")
    private Integer maxTokens;

    public DeepSeekProvider(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public String providerCode() {
        return "deepseek";
    }

    @Override
    public String modelName() {
        return model;
    }

    @Override
    public AiChatResult chat(AiChatRequest request) {
        return doChat(providerCode(), baseUrl, apiKey, model, maxTokens, request);
    }
}
