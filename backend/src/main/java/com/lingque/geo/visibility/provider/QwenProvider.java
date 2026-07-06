package com.lingque.geo.visibility.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.visibility.dto.AiChatRequest;
import com.lingque.geo.visibility.dto.AiChatResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class QwenProvider extends OpenAiCompatibleProvider {

    @Value("${QWEN_BASE_URL:https://dashscope.aliyuncs.com/compatible-mode/v1}")
    private String baseUrl;

    @Value("${QWEN_API_KEY:}")
    private String apiKey;

    @Value("${QWEN_MODEL:qwen-plus}")
    private String model;

    @Value("${QWEN_MAX_TOKENS:4096}")
    private Integer maxTokens;

    public QwenProvider(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public String providerCode() {
        return "qwen";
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
