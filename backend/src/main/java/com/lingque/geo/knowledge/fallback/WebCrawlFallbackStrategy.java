package com.lingque.geo.knowledge.fallback;

import com.lingque.geo.ai.fallback.AiFallbackRegistry;
import com.lingque.geo.ai.fallback.AiFallbackStrategy;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import jakarta.annotation.PostConstruct;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 网页采集 AI 降级策略。
 *
 * <p>当所有 AI Provider 不可用时，基于网页正文前 200 字生成一条兜底知识项，
 * 保证采集流程可演示、可导入，避免前端因无 API Key 长时间等待后失败。
 */
@Component
public class WebCrawlFallbackStrategy implements AiFallbackStrategy {

    private static final Pattern URL_PATTERN = Pattern.compile("网页 URL:\\s*(.+?)(?:\\n|\\r|$)");
    private static final Pattern TITLE_PATTERN = Pattern.compile("网页标题:\\s*(.+?)(?:\\n|\\r|$)");
    private static final Pattern BODY_PATTERN = Pattern.compile("网页正文内容：\\s*\\n\\s*(.+?)(?:\\n\\n请从|\\n请从|$)", Pattern.DOTALL);

    private final AiFallbackRegistry fallbackRegistry;
    @Value("${lingque.features.simulated-ai-fallback-enabled:false}")
    private boolean simulatedFallbackEnabled;

    public WebCrawlFallbackStrategy(AiFallbackRegistry fallbackRegistry) {
        this.fallbackRegistry = fallbackRegistry;
    }

    @PostConstruct
    public void register() {
        if (simulatedFallbackEnabled) fallbackRegistry.register(AiScenario.WEB_CRAWL, this);
    }

    @Override
    public AiChatResponse fallback(AiChatRequest request) {
        String userPrompt = request.userPrompt() == null ? "" : request.userPrompt();

        String url = extract(userPrompt, URL_PATTERN, "https://example.com");
        String title = extract(userPrompt, TITLE_PATTERN, "网页采集结果");
        String body = extractBody(userPrompt);
        String summary = body.length() > 200 ? body.substring(0, 200).trim() + "……" : body.trim();

        String answer = """
                [
                  {
                    "category": "company",
                    "title": "%s",
                    "content": "来源：%s。正文摘要：%s（当前为本地降级提取，配置 AI Provider 后可获得更结构化的知识项）。",
                    "confidenceScore": 60
                  }
                ]
                """.formatted(escapeJson(title), escapeJson(url), escapeJson(summary));

        return AiChatResponse.fallback("local", answer);
    }

    private String extract(String text, Pattern pattern, String defaultValue) {
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            String value = matcher.group(1).trim();
            if (!value.isEmpty()) {
                return value;
            }
        }
        return defaultValue;
    }

    private String extractBody(String text) {
        Matcher matcher = BODY_PATTERN.matcher(text);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        // 兜底：取整个 userPrompt 中非提示部分
        int idx = text.indexOf("网页正文内容：");
        if (idx >= 0) {
            String body = text.substring(idx + "网页正文内容：".length()).trim();
            idx = body.indexOf("请从");
            if (idx > 0) {
                body = body.substring(0, idx).trim();
            }
            return body;
        }
        return text;
    }

    private String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
