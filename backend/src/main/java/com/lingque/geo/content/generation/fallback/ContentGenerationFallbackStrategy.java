package com.lingque.geo.content.generation.fallback;

import com.lingque.geo.ai.fallback.AiFallbackRegistry;
import com.lingque.geo.ai.fallback.AiFallbackStrategy;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * AI 内容生成降级策略。
 *
 * <p>当所有 AI Provider 均不可用（如未配置 API Key）时，返回本地兜底内容，
 * 避免前端长时间等待后 500，同时保证用户可继续保存、编辑和发布流程。
 */
@Component
public class ContentGenerationFallbackStrategy implements AiFallbackStrategy {

  private final AiFallbackRegistry fallbackRegistry;

  public ContentGenerationFallbackStrategy(AiFallbackRegistry fallbackRegistry) {
    this.fallbackRegistry = fallbackRegistry;
  }

  @PostConstruct
  public void register() {
    fallbackRegistry.register(AiScenario.CONTENT_GENERATION, this);
  }

  @Override
  public AiChatResponse fallback(AiChatRequest request) {
    String userPrompt = request.userPrompt() == null ? "" : request.userPrompt();
    String topic = extractTopic(userPrompt);

    String answer = """
        {
          "title": "关于 %s 的内容草稿（本地降级生成）",
          "summary": "当前未配置可用的 AI Provider，系统已返回本地兜底内容。请配置 API Key 后重新生成以获得更高质量结果。",
          "content": "## 背景\\n\\n%s\\n\\n## 关键点\\n\\n- 当前为本地降级内容，用于保证流程可用。\\n- 配置 AI Provider（如 DeepSeek）后可获得更专业的生成结果。\\n- 您可以直接编辑本内容，或保存为草稿后重新生成。\\n\\n## 建议\\n\\n在 .env 或环境变量中配置 DEEPSEEK_API_KEY、DEEPSEEK_BASE_URL 和 DEEPSEEK_MODEL，然后再次调用生成接口。",
          "keywords": ["%s"],
          "tags": ["AI创文", "降级内容"],
          "faq": [
            {"question": "为什么是降级内容？", "answer": "系统未检测到可用的 AI Provider，因此返回本地模板内容以保证业务流程不中断。"},
            {"question": "如何获得更好的生成效果？", "answer": "请在环境变量中配置有效的 AI API Key，并确保网络可达。"}
          ],
          "cta": "配置 AI Provider 后重新生成"
        }
        """.formatted(topic, escapeJson(userPrompt), topic);

    return AiChatResponse.fallback("local", answer);
  }

  private String extractTopic(String userPrompt) {
    if (userPrompt == null || userPrompt.isBlank()) {
      return "GEO";
    }
    // 简单提取引号内或前 30 个字符作为主题
    int start = userPrompt.indexOf('"');
    if (start >= 0) {
      int end = userPrompt.indexOf('"', start + 1);
      if (end > start) {
        String quoted = userPrompt.substring(start + 1, end).trim();
        if (!quoted.isBlank()) {
          return quoted.length() > 30 ? quoted.substring(0, 30) : quoted;
        }
      }
    }
    String clean = userPrompt.replaceAll("[\\n\\r]", " ").trim();
    return clean.length() > 30 ? clean.substring(0, 30) : clean;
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
