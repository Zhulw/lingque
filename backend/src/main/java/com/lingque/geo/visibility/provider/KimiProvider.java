package com.lingque.geo.visibility.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.visibility.dto.AiChatRequest;
import com.lingque.geo.visibility.dto.AiChatResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class KimiProvider extends OpenAiCompatibleProvider {

    @Value("${KIMI_BASE_URL:https://api.moonshot.ai/v1}")
    private String baseUrl;

    @Value("${KIMI_API_KEY:}")
    private String apiKey;

    @Value("${KIMI_MODEL:kimi-k2-0711-preview}")
    private String model;

    @Value("${KIMI_MAX_TOKENS:4096}")
    private Integer maxTokens;

    public KimiProvider(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public String providerCode() {
        return "kimi";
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
