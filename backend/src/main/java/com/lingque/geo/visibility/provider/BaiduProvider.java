package com.lingque.geo.visibility.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.visibility.dto.AiChatRequest;
import com.lingque.geo.visibility.dto.AiChatResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class BaiduProvider extends OpenAiCompatibleProvider {

    @Value("${BAIDU_BASE_URL:https://qianfan.baidubce.com/v2}")
    private String baseUrl;

    @Value("${BAIDU_API_KEY:}")
    private String apiKey;

    @Value("${BAIDU_MODEL:}")
    private String model;

    @Value("${BAIDU_MAX_TOKENS:4096}")
    private Integer maxTokens;

    public BaiduProvider(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public String providerCode() {
        return "baidu";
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
