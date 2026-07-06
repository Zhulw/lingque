package com.lingque.geo.visibility.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.visibility.dto.AiChatRequest;
import com.lingque.geo.visibility.dto.AiChatResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class HunyuanProvider extends OpenAiCompatibleProvider {

    @Value("${HUNYUAN_BASE_URL:https://api.hunyuan.cloud.tencent.com/v1}")
    private String baseUrl;

    @Value("${HUNYUAN_API_KEY:}")
    private String apiKey;

    @Value("${HUNYUAN_MODEL:hunyuan-lite}")
    private String model;

    @Value("${HUNYUAN_MAX_TOKENS:4096}")
    private Integer maxTokens;

    public HunyuanProvider(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public String providerCode() {
        return "hunyuan";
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
