package com.lingque.geo.ai.provider.openai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.config.AiProviderConfig;
import com.lingque.geo.ai.service.AiProviderConfigService;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.provider.AiProvider;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PerplexityAiProvider extends OpenAiCompatibleProvider implements AiProvider {

    private final AiProviderConfigService configService;

    public PerplexityAiProvider(ObjectMapper objectMapper,
                                RestClient.Builder restClientBuilder,
                                AiProviderConfigService configService) {
        super(objectMapper, restClientBuilder);
        this.configService = configService;
    }

    @Override
    public String code() {
        return "perplexity";
    }

    @Override
    public AiChatResponse chat(AiChatRequest request) {
        AiProviderConfig config = configService.resolve(null, code(), request.scenario());
        return doChat(config, request);
    }
}