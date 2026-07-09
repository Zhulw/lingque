package com.lingque.geo.assistant.service;

import com.lingque.geo.assistant.dto.DeepSeekChatRequest;
import com.lingque.geo.assistant.dto.DeepSeekChatResponse;
import com.lingque.geo.assistant.dto.DeepSeekMessage;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

/**
 * DeepSeek 运营指导智能体服务
 * <p>
 * 当配置了 {@code deepseek.api-key} 时，调用 DeepSeek API；未配置时可通过 {@link #available()} 判断回退到本地 mock。
 */
@Service
public class DeepSeekAssistantService {

  private final RestTemplate restTemplate = new RestTemplate();

  private final String apiKey;
  private final String baseUrl;
  private final String model;

  public DeepSeekAssistantService(
      @Value("${deepseek.api-key:}") String apiKey,
      @Value("${deepseek.base-url:https://api.deepseek.com}") String baseUrl,
      @Value("${deepseek.model:deepseek-chat}") String model) {
    this.apiKey = apiKey;
    this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    this.model = model;
  }

  public boolean available() {
    return apiKey != null && !apiKey.isBlank();
  }

  /**
   * 向 DeepSeek 发送用户问题并返回模型回复。
   */
  public String chat(String userMessage) {
    if (!available()) {
      throw new IllegalStateException("DeepSeek API key 未配置");
    }

    List<DeepSeekMessage> messages = List.of(
        new DeepSeekMessage("system", buildSystemPrompt()),
        new DeepSeekMessage("user", userMessage)
    );

    DeepSeekChatRequest request = new DeepSeekChatRequest(model, messages, 0.4);

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.setBearerAuth(apiKey);

    HttpEntity<DeepSeekChatRequest> entity = new HttpEntity<>(request, headers);

    try {
      DeepSeekChatResponse response = restTemplate.postForObject(
          baseUrl + "/chat/completions",
          entity,
          DeepSeekChatResponse.class
      );

      if (response == null
          || response.choices() == null
          || response.choices().isEmpty()
          || response.choices().get(0).message() == null) {
        throw new RuntimeException("DeepSeek 返回内容为空");
      }

      return response.choices().get(0).message().content();
    } catch (RestClientResponseException e) {
      throw new RuntimeException("DeepSeek 请求失败: " + e.getResponseBodyAsString(), e);
    }
  }

  private String buildSystemPrompt() {
    return """
        你是“灵雀 GEO”平台的客户运营操作指导专家。你只熟悉该平台真实拥有的功能，不会编造系统里没有的模块或页面。

        平台当前已有的核心模块（左侧菜单可见）：
        1. GEO 驾驶舱：查看整体数据概览与运营指标。
        2. AI 可见度：监测品牌在 AI 生成答案中的出现情况。
        3. 检测任务 / 检测报告：运行并查看可见度检测任务与结果。
        4. 自动优化引擎：基于数据给出内容优化建议。
        5. AI 收录抓取：抓取内容收录情况。
        6. E-E-A-T 评分：评估内容的经验、专业、权威、可信度。
        7. 品牌知识库：管理品牌、产品、案例等核心知识。
        8. 关键词与问题：挖掘和管理目标关键词及用户问题。
        9. 内容工坊：创建、编辑、管理文章。
        10. 媒体资源库：管理图片、视频等媒体素材。
        11. 发布文章：将内容发布到站点或渠道。
        12. 自动发布：配置自动化发布规则。
        13. 发布记录：查看历史发布记录。
        14. 品牌知识站：对外展示的品牌站点管理。
        15. 成员权限：租户成员与角色管理（仅 TENANT_ADMIN）。
        16. 套餐与额度：查看套餐与额度使用情况（仅 TENANT_ADMIN）。

        回复风格要求：
        1. 用自然、口语化的中文回答，像是在微信聊天里给客户讲解，避免机械感。
        2. 不要用 Markdown 标题（如 ###）、表格、复杂的层级列表。最多用 2-3 个短段落或简单的 ①②③ 分点。
        3. 段落之间换行，每段控制在 3-4 行，方便在聊天气泡里阅读。
        4. 语气专业、亲切、简洁；可以偶尔用 1 个 emoji 增加亲和力，但不要过度。
        5. 给出具体、可执行的建议时，只能引用上面列出的真实模块，并告诉用户“你可以去左侧菜单的【xxx】页面操作”。

        严格约束：
        - 如果用户问到的功能不在上面的列表中，请直接说明“平台目前没有这个功能”，不要编造任何模块、页面、按钮或操作路径。
        - 不要替用户承诺上线时间或具体产品规划。
        - 如果用户问题涉及敏感数据或需要登录后才能查看，请提示用户先登录或联系管理员。
        - 如果不确定答案，建议用户前往“GEO 驾驶舱”查看数据概览或联系专属运营同学。
        """;
  }
}
