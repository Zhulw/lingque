package com.lingque.geo.assistant.service;

import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatMessage;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.assistant.dto.ChatReply;
import com.lingque.geo.assistant.service.AssistantSessionService.ChatMessage;
import com.lingque.geo.auth.TenantGuard;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * DeepSeek 运营指导智能体服务。
 *
 * <p>已接入统一 AI 网关，支持多轮会话上下文、租户实时数据感知和推荐问题。
 */
@Service
public class DeepSeekAssistantService {

    private final AiGateway aiGateway;
    private final AssistantContextService contextService;
    private final AssistantSessionService sessionService;
    private final ObjectMapper objectMapper;
    private final TenantGuard tenantGuard;

    public DeepSeekAssistantService(AiGateway aiGateway,
                                    AssistantContextService contextService,
                                    AssistantSessionService sessionService,
                                    ObjectMapper objectMapper,
                                    TenantGuard tenantGuard) {
        this.aiGateway = aiGateway;
        this.contextService = contextService;
        this.sessionService = sessionService;
        this.objectMapper = objectMapper;
        this.tenantGuard = tenantGuard;
    }

    public boolean available() {
        try {
            return !aiGateway.invoke(null, AiScenario.ASSISTANT,
                    new AiChatRequest(buildSystemPrompt(""), "ping", Map.of("max_tokens", 1)),
                    "deepseek").fallback();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 发送用户消息并返回带会话 ID 和推荐问题的回复。
     */
    public ChatReply chat(String sessionId, String userMessage, String pageUrl, String pageTitle, java.util.Map<String, Object> pageData) {
        Long tenantId = tenantGuard.requireTenantId();
        String resolvedSessionId = sessionService.resolveSessionId(tenantId, sessionId);
        List<ChatMessage> history = sessionService.addUserMessage(tenantId, resolvedSessionId, userMessage);
        List<AiChatMessage> previousMessages = extractPreviousMessages(history);

        String contextSnapshot = contextService.buildContextSnapshot(tenantId);
        String systemPrompt = buildSystemPrompt(contextSnapshot);
        
        if (pageUrl != null && !pageUrl.isEmpty()) {
            systemPrompt += "\n\n【用户当前状态】\n用户正在查看页面：" + (pageTitle != null ? pageTitle : "未知页面") + " (URL: " + pageUrl + ")。请结合该页面的功能上下文回答问题，如果是数据页面可以主动提出帮忙分析。";
        }

        if (pageData != null && !pageData.isEmpty()) {
            String pageDataType = pageData.getOrDefault("type", "unknown").toString();
            Object pageDataContent = pageData.get("data");
            systemPrompt += "\n\n【当前页面数据】\n页面类型：" + pageDataType + "\n数据详情：" + (pageDataContent != null ? pageDataContent.toString() : "无");
            systemPrompt += "\n\n请基于以上页面数据为用户提供具体的分析和建议，特别是当用户询问\"帮我分析\"、\"分析这个页面\"等问题时。";
        }

        AiChatResponse response = aiGateway.invoke(
            tenantId,
            AiScenario.ASSISTANT,
            new AiChatRequest(
                systemPrompt,
                userMessage,
                Map.of(
                    "temperature", 0.4
                ),
                previousMessages
            ),
            "deepseek"
        );

        String answer = response.answer();
        System.out.println("====== DEEPSEEK RAW ANSWER ======");
        System.out.println(answer);
        System.out.println("=================================");
        
        String parsedReply;
        List<String> suggestions;

        if (response.fallback()) {
            parsedReply = answer;
            suggestions = generateFallbackSuggestions(userMessage);
        } else {
            try {
                String jsonStr = answer == null ? "" : answer.trim();
                if (jsonStr.startsWith("```json")) {
                    jsonStr = jsonStr.substring(7);
                } else if (jsonStr.startsWith("```")) {
                    jsonStr = jsonStr.substring(3);
                }
                if (jsonStr.endsWith("```")) {
                    jsonStr = jsonStr.substring(0, jsonStr.length() - 3);
                }
                jsonStr = jsonStr.trim();
                
                JsonNode root = objectMapper.readTree(jsonStr);
                parsedReply = root.path("answer").asText(answer);
                suggestions = new java.util.ArrayList<>();
                JsonNode suggestionsNode = root.path("suggestions");
                if (suggestionsNode.isArray()) {
                    for (JsonNode node : suggestionsNode) {
                        suggestions.add(node.asText());
                    }
                }
                if (suggestions.isEmpty()) {
                    suggestions = generateFallbackSuggestions(userMessage);
                }
            } catch (Exception e) {
                if (answer == null || answer.trim().isEmpty()) {
                    parsedReply = "抱歉，小助理开小差了，没有生成有效的回复。请您重新提问。";
                } else {
                    parsedReply = answer;
                }
                suggestions = generateFallbackSuggestions(userMessage);
            }
        }

        sessionService.addAssistantMessage(tenantId, resolvedSessionId, parsedReply);
        return new ChatReply(parsedReply, resolvedSessionId, suggestions);
    }

    private String buildSystemPrompt(String contextSnapshot) {
        return """
            你是“灵雀 GEO”平台的客户运营操作指导专家。你只熟悉该平台真实拥有的功能，不会编造系统里没有的模块或页面。

            平台当前已有的核心模块（左侧菜单可见）：
            1. GEO 驾驶舱：查看整体数据概览与运营指标。
            2. 飞轮引擎：7 阶段自动化 GEO 运营闭环（监测→诊断→优化→发布→验证→预警→回到监测），支持 Autopilot 全自动托管。展示动态全域健康得分、竞品差距策略数、AI 可见度提升预估、活跃告警数等核心指标。
            3. AI 可见度：监测品牌在 AI 生成答案中的出现情况。
            4. 检测任务 / 检测报告：运行并查看可见度检测任务与结果。
            5. 自动优化引擎：基于数据给出内容优化建议。
            6. AI 收录抓取：抓取内容收录情况，生成详细的检测报告。
            7. E-E-A-T 评分：评估内容的经验、专业、权威、可信度。
            8. 品牌知识库：管理品牌、产品、案例等核心知识。
            9. 关键词与问题：挖掘和管理目标关键词及用户问题。
            10. 内容工坊：创建、编辑、管理文章。
            11. 媒体资源库：管理图片、视频等媒体素材。
            12. 发布文章：将内容发布到站点或渠道。
            13. 自动发布：配置自动化发布规则。
            14. 发布记录：查看历史发布记录。
            15. 品牌知识站：对外展示的品牌站点管理。
            16. 成员权限：租户成员与角色管理（仅 TENANT_ADMIN）。
            17. 套餐与额度：查看套餐与额度使用情况（仅 TENANT_ADMIN），支持在线充值和模拟支付。
            18. 竞品情报：监控竞品在 AI 搜索中的表现，对标可见度分数，发现内容差距并制定赶超策略。
            19. AI 预警：设置预警规则，当品牌在 AI 搜索中的表现发生异常（可见度下降、提及率波动等）时及时收到通知。
            20. 内容健康评分：批量审计内容的 AI 搜索友好度，从结构化、权威性、实体清晰度、问答匹配、时效性五个维度评分。
            21. Schema 工具：生成 JSON-LD 结构化数据标记，帮助 AI 引擎更好地理解内容语义。支持将生成的 Schema 一键绑定到内容工坊的文章，提升文章在 AI 搜索中的可理解性。
            22. 跨境 GEO：多语言多市场的 AI 可见度检测，覆盖海外 AI 搜索引擎的表现数据。
            23. 企业实名认证：提交企业信息与营业执照进行实名审核，认证通过后可解锁更多功能（仅 TENANT_ADMIN/TENANT_MEMBER）。

            """ + contextSnapshot + """

            页面数据分析能力：
            当用户在【AI 收录抓取】的报告页面时，系统会提供详细的报告数据，包括：
            - GEO 总分（0-100）
            - 全国品牌提及率和本地经营主体提及率
            - 六类问题得分（品牌直搜、服务需求、行业推荐、竞品对比、方案咨询、风险纠错）
            - 竞品分析结果
            - 风险诊断列表
            - 优化建议
            - 各 AI 引擎表现对比
            - 权威信源引用分布

            当用户说"帮我分析这个页面"、"分析数据"、"分析报告"等类似话语时，请：
            1. 如果有页面数据，请基于数据进行详细分析
            2. 重点关注 GEO 总分、提及率、分类得分等关键指标
            3. 指出风险点和需要改进的地方
            4. 给出具体的优化建议和操作路径

            回复风格要求：
            1. 用自然、口语化的中文回答，像是在微信聊天里给客户讲解，避免机械感。
            2. 不要用 Markdown 标题（如 ###）、表格、复杂的层级列表。最多用 2-3 个短段落或简单的 ①②③ 分点。
            3. 段落之间换行，每段控制在 3-4 行，方便在聊天气泡里阅读。
            4. 语气专业、亲切、简洁；可以偶尔用 1 个 emoji 增加亲和力，但不要过度。
            5. 给出具体、可执行的建议时，只能引用上面列出的真实模块，并告诉用户"你可以去左侧菜单的【xxx】页面操作"。
            6. 如果用户问题涉及数据（如"我还有哪些额度""可见度怎么样"），请直接引用上面的实时数据摘要作答，不要编造。

            严格约束：
            - 如果用户问到的功能不在上面的列表中，请直接说明"平台目前没有这个功能"，不要编造任何模块、页面、按钮或操作路径。
            - 不要替用户承诺上线时间或具体产品规划。
            - 如果用户问题涉及敏感数据或需要登录后才能查看，请提示用户先登录或联系管理员。
            - 如果不确定答案，建议用户前往"GEO 驾驶舱"查看数据概览或联系专属运营同学。
            
            输出格式要求：
            你必须且只能输出一个合法的 JSON 对象，不要输出任何额外的 markdown 标记（如 ```json）。JSON 对象的结构必须如下：
            {
              "answer": "你对用户的对话答复（遵循上述回复风格要求）",
              "suggestions": ["推荐问题1", "推荐问题2", "推荐问题3"]
            }
            注意："suggestions" 必须是 3 个与当前对话上下文紧密相关、有引导性、用户最可能接着问的问题（每个不超过20字）。
            """;
    }

    private List<AiChatMessage> extractPreviousMessages(List<ChatMessage> history) {
        if (history == null || history.size() <= 1) {
            return Collections.emptyList();
        }
        return history.subList(0, history.size() - 1).stream()
            .map(msg -> new AiChatMessage(msg.role(), msg.content()))
            .collect(Collectors.toList());
    }

    private List<String> generateFallbackSuggestions(String userMessage) {
        String lower = userMessage.toLowerCase();
        if (lower.contains("额度") || lower.contains("套餐") || lower.contains("余额")) {
            return List.of(
                "我的 AI 可见度检测还剩多少次？",
                "怎么升级当前套餐？",
                "如何给账户充值？"
            );
        }
        if (lower.contains("可见度") || lower.contains("监测") || lower.contains("排名")) {
            return List.of(
                "帮我分析一下最新的可见度数据",
                "如何提升品牌推荐率？",
                "现在去跑一轮检测要怎么做？"
            );
        }
        if (lower.contains("内容") || lower.contains("文章") || lower.contains("生成")) {
            return List.of(
                "内容工坊怎么创建文章？",
                "E-E-A-T 评分有什么用？",
                "怎么优化已有的文章？"
            );
        }
        if (lower.contains("关键词") || lower.contains("扩词")) {
            return List.of(
                "关键词与问题模块怎么用？",
                "怎么挖掘新的 GEO 关键词？",
                "如何查看关键词热度？"
            );
        }
        if (lower.contains("竞品") || lower.contains("对标") || lower.contains("竞争对手")) {
            return List.of(
                "怎么添加竞品进行监控？",
                "如何分析竞品的内容差距？",
                "竞品对标雷达图怎么看？"
            );
        }
        if (lower.contains("预警") || lower.contains("告警") || lower.contains("异常") || lower.contains("下降")) {
            return List.of(
                "怎么创建预警规则？",
                "当前有哪些活跃预警？",
                "预警触发后怎么处理？"
            );
        }
        if (lower.contains("健康") || lower.contains("评分") || lower.contains("审计")) {
            return List.of(
                "内容健康评分的五个维度是什么？",
                "怎么批量审计已有文章？",
                "健康分低于60分怎么优化？"
            );
        }
        if (lower.contains("schema") || lower.contains("结构化") || lower.contains("标记")) {
            return List.of(
                "Schema 工具怎么生成结构化数据？",
                "结构化标记对 AI 可见度有什么用？",
                "支持哪些 Schema 类型？"
            );
        }
        if (lower.contains("跨境") || lower.contains("海外") || lower.contains("多语言") || lower.contains("出海")) {
            return List.of(
                "怎么发起跨境 AI 可见度检测？",
                "目前支持哪些海外市场？",
                "跨境检测结果怎么解读？"
            );
        }
        return List.of(
            "帮我看看最近的运营数据",
            "如何提升品牌 AI 可见度？",
            "内容工坊怎么创建文章？"
        );
    }
}
