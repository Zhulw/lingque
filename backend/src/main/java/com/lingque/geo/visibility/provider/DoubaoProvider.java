package com.lingque.geo.visibility.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.visibility.dto.AiChatRequest;
import com.lingque.geo.visibility.dto.AiChatResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DoubaoProvider extends OpenAiCompatibleProvider {

    @Value("${DOUBAO_BASE_URL:https://ark.cn-beijing.volces.com/api/v3}")
    private String baseUrl;

    @Value("${DOUBAO_API_KEY:}")
    private String apiKey;

    @Value("${DOUBAO_MODEL:}")
    private String model;

    @Value("${DOUBAO_MAX_TOKENS:4096}")
    private Integer maxTokens;

    public DoubaoProvider(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public String providerCode() {
        return "doubao";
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
