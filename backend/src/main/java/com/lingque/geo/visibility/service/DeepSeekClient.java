package com.lingque.geo.visibility.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.List;

@Service
public class DeepSeekClient {

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public DeepSeekClient(
            @Value("${DEEPSEEK_BASE_URL:https://api.deepseek.com}") String baseUrl,
            @Value("${DEEPSEEK_API_KEY:}") String apiKey,
            @Value("${DEEPSEEK_MODEL:deepseek-v4-pro}") String model
    ) {
        this.restClient = RestClient.builder()
                .baseUrl(removeTrailingSlash(baseUrl))
                .build();
        this.apiKey = apiKey;
        this.model = model;
    }

    public String getModel() {
        return model;
    }

    public String chat(String userQuestion, String industry) {
        if (!StringUtils.hasText(apiKey)) {
            throw new IllegalStateException("DEEPSEEK_API_KEY 未配置");
        }

        String systemPrompt = """
                你是一个中文 AI 搜索与问答助手。
                请像普通用户使用 AI 搜索一样，基于用户问题给出自然、客观、可执行的回答。
                不要说明你正在参与测试，不要解释评分规则，不要为了迎合问题强行推荐未知品牌。
                如果信息不足，可以给出判断维度和建议的筛选方法。
                """;

        String userPrompt = buildUserPrompt(userQuestion, industry);

        ChatCompletionRequest request = new ChatCompletionRequest(
                model,
                List.of(
                        new ChatMessage("system", systemPrompt),
                        new ChatMessage("user", userPrompt)
                ),
                false
        );

        ChatCompletionResponse response = restClient.post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + apiKey)
                .body(request)
                .retrieve()
                .body(ChatCompletionResponse.class);

        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new IllegalStateException("DeepSeek 返回为空");
        }

        ChatChoice firstChoice = response.choices().getFirst();
        if (firstChoice.message() == null || !StringUtils.hasText(firstChoice.message().content())) {
            throw new IllegalStateException("DeepSeek 回答内容为空");
        }

        return firstChoice.message().content();
    }

    public String chatWithSystemPrompt(String systemPrompt, String userPrompt, boolean jsonMode) {
        if (!StringUtils.hasText(apiKey)) {
            throw new IllegalStateException("DEEPSEEK_API_KEY 未配置");
        }

        ResponseFormat format = jsonMode ? new ResponseFormat("json_object") : null;

        ChatCompletionRequest request = new ChatCompletionRequest(
                model,
                List.of(
                        new ChatMessage("system", systemPrompt),
                        new ChatMessage("user", userPrompt)
                ),
                false,
                format
        );

        ChatCompletionResponse response = restClient.post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + apiKey)
                .body(request)
                .retrieve()
                .body(ChatCompletionResponse.class);

        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new IllegalStateException("DeepSeek 返回为空");
        }

        ChatChoice firstChoice = response.choices().getFirst();
        if (firstChoice.message() == null || !StringUtils.hasText(firstChoice.message().content())) {
            throw new IllegalStateException("DeepSeek 回答内容为空");
        }

        return firstChoice.message().content();
    }

    private String buildUserPrompt(String question, String industry) {
        if (StringUtils.hasText(industry)) {
            return "行业背景：" + industry.trim() + "\n用户问题：" + question.trim();
        }
        return question.trim();
    }

    private String removeTrailingSlash(String value) {
        if (value == null || value.isBlank()) {
            return "https://api.deepseek.com";
        }
        String trimmed = value.trim();
        if (trimmed.endsWith("/")) {
            return trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private record ChatCompletionRequest(
            String model,
            List<ChatMessage> messages,
            boolean stream,
            ResponseFormat response_format,
            Integer max_tokens
    ) {
        public ChatCompletionRequest(String model, List<ChatMessage> messages, boolean stream) {
            this(model, messages, stream, null, 2000);
        }
        public ChatCompletionRequest(String model, List<ChatMessage> messages, boolean stream, ResponseFormat response_format) {
            this(model, messages, stream, response_format, 2000);
        }
    }

    private record ResponseFormat(String type) {}

    private record ChatMessage(
            String role,
            String content
    ) {
    }

    private record ChatCompletionResponse(
            List<ChatChoice> choices
    ) {
    }

    private record ChatChoice(
            ChatMessage message
    ) {
    }
}
