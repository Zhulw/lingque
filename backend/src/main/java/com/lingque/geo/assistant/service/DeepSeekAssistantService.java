package com.lingque.geo.assistant.service;

import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatMessage;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.assistant.dto.ChatReply;
import com.lingque.geo.assistant.dto.ChatReply.ActionDraft;
import com.lingque.geo.assistant.service.AssistantSessionService.ChatMessage;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * DeepSeek 运营指导智能体服务。
 *
 * <p>已接入统一 AI 网关，支持多轮会话上下文、租户实时数据感知和推荐问题。
 */
@Service
public class DeepSeekAssistantService {

    private static final Logger logger = LoggerFactory.getLogger(DeepSeekAssistantService.class);

    /** 页面数据注入 system prompt 的最大字符数，避免超长数据撑爆上下文 */
    private static final int MAX_PAGE_DATA_CHARS = 6000;

    /** 多轮会话中最多携带的历史消息数（兼顾连续性与响应速度） */
    private static final int MAX_HISTORY_TURNS = 10;

    /** 单条历史消息注入的最大字符数 */
    private static final int MAX_HISTORY_MSG_CHARS = 1200;

    /** 允许小助理输出的系统内跳转路径前缀白名单 */
    private static final List<String> ALLOWED_ACTION_URL_PREFIXES = List.of(
        "/workspace/dashboard", "/workspace/monitoring", "/workspace/crawler",
        "/workspace/flywheel", "/workspace/acquisition", "/workspace/competitor", "/workspace/alert",
        "/workspace/content-health", "/workspace/articles", "/workspace/keywords",
        "/workspace/brand", "/workspace/optimizer", "/workspace/schema",
        "/workspace/cross-border", "/workspace/settings", "/workspace/private-domain",
        "/workspace/recommendation", "/workspace/brand-truth", "/workspace/opportunities", "/workspace/action-center", "/workspace/results", "/workspace/tutorial",
        "/workspace/collaboration", "/workspace/media", "/workspace/publish",
        "/workspace/automations", "/workspace/records", "/workspace/wallet",
        "/workspace/site", "/workspace/quick-start", "/workspace/eeat", "/workspace/identity"
    );

    private final AiGateway aiGateway;
    private final AssistantContextService contextService;
    private final AssistantSessionService sessionService;
    private final ObjectMapper objectMapper;
    private final TenantGuard tenantGuard;
    private final AssistantActionService actionService;

    @Autowired
    public DeepSeekAssistantService(AiGateway aiGateway,
                                    AssistantContextService contextService,
                                    AssistantSessionService sessionService,
                                    ObjectMapper objectMapper,
                                    TenantGuard tenantGuard,
                                    AssistantActionService actionService) {
        this.aiGateway = aiGateway;
        this.contextService = contextService;
        this.sessionService = sessionService;
        this.objectMapper = objectMapper;
        this.tenantGuard = tenantGuard;
        this.actionService = actionService;
    }

    DeepSeekAssistantService(AiGateway aiGateway, AssistantContextService contextService,
                             AssistantSessionService sessionService, ObjectMapper objectMapper,
                             TenantGuard tenantGuard) {
        this(aiGateway, contextService, sessionService, objectMapper, tenantGuard, null);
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

        String contextSnapshot;
        try {
            contextSnapshot = contextService.buildContextSnapshot(tenantId);
        } catch (Exception error) {
            contextSnapshot = "\n=== 当前租户实时数据摘要 ===\n部分实时数据暂不可用，请基于系统功能知识继续回答。\n=== 数据摘要结束 ===\n";
            logger.warn("运营智能体上下文构建失败，已使用最小上下文: errorType={}",
                    error.getClass().getSimpleName());
        }
        String systemPrompt = buildSystemPrompt(contextSnapshot)
            + "\n当前登录角色：" + (UserContext.getRole() == null ? "TENANT_MEMBER" : UserContext.getRole())
            + "。涉及企业配置、获客任务创建等管理员动作时，普通成员只能查看或生成协作任务，不能执行。";
        
        if (pageUrl != null && !pageUrl.isEmpty()) {
            systemPrompt += "\n\n【用户当前状态】\n用户正在查看页面：" + (pageTitle != null ? pageTitle : "未知页面") + " (URL: " + pageUrl + ")。请结合该页面的功能上下文回答问题，如果是数据页面可以主动提出帮忙分析。";
        }

        if (pageData != null && !pageData.isEmpty()) {
            String pageDataType = pageData.getOrDefault("type", "unknown").toString();
            Object pageDataContent = pageData.get("data");
            String dataText = pageDataContent != null ? pageDataContent.toString() : "无";
            // 智能截断：防止超长页面数据（如逐题分析详情）撑爆上下文，仅保留关键摘要
            if (dataText.length() > MAX_PAGE_DATA_CHARS) {
                dataText = dataText.substring(0, MAX_PAGE_DATA_CHARS) + "\n……(数据过长，已截断至 " + MAX_PAGE_DATA_CHARS + " 字符)";
            }
            systemPrompt += "\n\n【当前页面数据】\n页面类型：" + pageDataType + "\n数据详情：" + dataText;
            systemPrompt += "\n\n请基于以上页面数据为用户提供具体的分析和建议，特别是当用户询问\"帮我分析\"、\"分析这个页面\"等问题时。";
        }

        AiChatResponse response;
        try {
            response = aiGateway.invoke(
                tenantId,
                AiScenario.ASSISTANT,
                new AiChatRequest(
                    systemPrompt,
                    userMessage,
                    Map.of("temperature", 0.4),
                    previousMessages
                ),
                "deepseek"
            );
        } catch (Exception error) {
            logger.warn("运营智能体模型调用失败，已切换本地服务: errorType={}",
                    error.getClass().getSimpleName());
            response = AiChatResponse.fallback("local", localFallbackAnswer(userMessage));
        }

        String answer = response.answer();
        String actionUrl = null;
        ActionDraft actionDraft = null;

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
                JsonNode actionNode = root.path("actionUrl");
                actionUrl = sanitizeActionUrl(actionNode.isTextual() ? actionNode.asText() : null);
                actionDraft = parseActionDraft(root.path("actionDraft"), actionUrl);
                if (actionDraft != null && actionService != null) {
                    try {
                        actionDraft = actionService.prepare(actionDraft);
                    } catch (Exception ignored) {
                        actionDraft = actionDraft.withoutExecutableAction();
                    }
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
        return new ChatReply(parsedReply, resolvedSessionId, suggestions, actionUrl, actionDraft);
    }

    ActionDraft parseActionDraft(JsonNode node, String fallbackActionUrl) {
        if (node == null || !node.isObject()) {
            return null;
        }
        String title = limit(node.path("title").asText(""), 80);
        if (title.isBlank()) {
            return null;
        }
        String description = limit(node.path("description").asText(""), 600);
        String priority = node.path("priority").asText("MEDIUM").trim().toUpperCase();
        if (!List.of("HIGH", "MEDIUM", "LOW").contains(priority)) {
            priority = "MEDIUM";
        }
        int dueDays = Math.max(1, Math.min(30, node.path("dueDays").asInt(3)));
        String draftActionUrl = sanitizeActionUrl(node.path("actionUrl").asText(null));
        String actionType = limit(node.path("actionType").asText(""), 64).toUpperCase();
        Map<String, Object> parameters = Map.of();
        if (node.path("parameters").isObject()) {
            parameters = objectMapper.convertValue(node.path("parameters"),
                new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
        }
        return new ActionDraft(title, description, priority, dueDays,
            draftActionUrl == null ? fallbackActionUrl : draftActionUrl,
            null, actionType.isBlank() ? null : actionType, parameters, false, null);
    }

    private String limit(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String normalized = value.trim();
        return normalized.length() <= maxLength ? normalized : normalized.substring(0, maxLength);
    }

    /**
     * 校验并规整小助理输出的跳转地址，仅允许系统内白名单路径，防止编造外链或非法路径。
     */
    private String sanitizeActionUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return null;
        }
        String trimmed = rawUrl.trim();
        if (trimmed.contains("..") || trimmed.contains("://") || trimmed.startsWith("//")) {
            return null;
        }
        for (String prefix : ALLOWED_ACTION_URL_PREFIXES) {
            if (trimmed.startsWith(prefix)) {
                return trimmed;
            }
        }
        return null;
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
            17. 套餐与额度：查看套餐与额度使用情况（仅 TENANT_ADMIN）；只有平台已配置真实支付渠道时才可在线充值。
            18. 竞品情报：监控竞品在 AI 搜索中的表现，对标可见度分数，发现内容差距并制定赶超策略。
            19. AI 预警：设置预警规则，当品牌在 AI 搜索中的表现发生异常（可见度下降、提及率波动等）时及时收到通知。
            20. 内容健康评分：批量审计内容的 AI 搜索友好度，从结构化、权威性、实体清晰度、问答匹配、时效性五个维度评分。
            21. Schema 工具：生成 JSON-LD 结构化数据标记，帮助 AI 引擎更好地理解内容语义。支持将生成的 Schema 一键绑定到内容工坊的文章，提升文章在 AI 搜索中的可理解性。
            22. 跨境 GEO：多语言多市场的 AI 可见度检测，覆盖海外 AI 搜索引擎的表现数据。
            23. 企业实名认证：提交企业信息与营业执照进行实名审核，认证通过后可解锁更多功能（仅 TENANT_ADMIN/TENANT_MEMBER）。
            24. 设置中心：统一管理个人偏好与组织资料，入口在左下角或顶栏"设置"。包含：
               - 个人设置：个人资料（昵称/头像/联系方式）、AI 引擎配置（DeepSeek/通义/豆包等 API Key 与连通性测试）、通知设置（邮件通知）、监测计划、市场设置、高级设置、账号安全（修改密码）。
               - 组织设置（仅 TENANT_ADMIN）：组织资料（企业 Logo/官网/规模/简介/地区/时区/品牌色）、成员管理、SSO 单点登录配置、API Key 管理、审计日志。
            25. AI 收录检测报告：为任务生成的可视化检测报告，包含 GEO 总分、各引擎收录矩阵、六类问题得分、竞品出现次数、风险诊断与优化建议，支持"让小助理分析"和导出 PDF。
            26. 报告分享：可生成带有效期与密码的分享链接，方便把报告分享给其他人查看。
            27. 智能获客中心：关键词、同城、行业、白名单四类获客任务；启动前必须完成企业自己的官方平台授权。
            28. AI 员工与私域：企业知识、人设、统一私信、客户画像、合规群发、朋友圈计划和企业商机；外发消息必须人工审核并走官方通道。
            29. 客户成果中心：展示客户健康度、价值达成、关键里程碑、风险和支持工单。
            30. 增长行动中心：Prompt 趋势发现、URL 级引用地图、发布前引用预测和 Agent 内容交付。
            31. 团队协作：企业成员共享评论和任务，AI 顾问可以在用户确认后创建任务。
            32. 新手学院与快速入驻：按步骤完成企业资料、知识库、AI 引擎、监测、创作、发布和回测。
            33. AI 生图：根据文章结构规划并生成配图，生成前检查企业额度与图像模型配置。

            """ + contextSnapshot + """

            页面数据分析能力：
            当用户正在查看【AI 收录检测】报告页、监测结果页、驾驶舱等数据页面时，系统会提供当前页面的真实数据（页面类型 + 数据详情）。
            - GEO 总分（0-100）、全国品牌提及率、本地经营主体提及率
            - 六类问题得分（品牌直搜、服务需求、行业推荐、竞品对比、方案咨询、风险纠错）
            - 竞品分析结果、风险诊断列表、优化建议
            - 各 AI 引擎表现对比、权威信源引用分布

            当用户说"帮我分析这个页面"、"分析数据"、"分析报告"等类似话语时，请：
            1. 如果有页面数据，请基于数据进行详细分析
            2. 重点关注 GEO 总分、提及率、分类得分等关键指标
            3. 指出风险点和需要改进的地方
            4. 给出具体的优化建议和操作路径

            客户成功式回复要求：
            1. 先直接回答用户最关心的结论，再补充原因和下一步，不要用空泛开场白。
            2. 根据用户当前页面和实时数据个性化回答；能引用真实数值时必须引用，不能只讲通用知识。
            3. 回答分为“结论 → 建议动作 → 预期结果”，最多 3 个短段落或 ①②③ 分点，适合聊天窗口快速阅读。
            4. 操作指导必须使用“入口 → 操作 → 结果”的表达，并优先推荐一个最值得立即执行的动作。
            5. 若发现风险，说明风险等级、影响和处理优先级；若数据表现良好，也要明确肯定并给出保持方法。
            6. 对模糊问题先基于当前页面给出有用判断，再用一句简短追问缩小范围，不要只反问用户。
            7. 语气专业、温暖、有主见，称呼用“你”，避免客服套话；最多使用 1 个恰当 emoji。
            8. 只能引用真实模块。涉及数据时直接引用实时摘要，严禁编造数值、功能或执行结果。

            严格约束：
            - 如果用户问到的功能不在上面的列表中，请直接说明"平台目前没有这个功能"，不要编造任何模块、页面、按钮或操作路径。
            - 不要替用户承诺上线时间或具体产品规划。
            - 如果用户问题涉及敏感数据或需要登录后才能查看，请提示用户先登录或联系管理员。
            - 如果不确定答案，建议用户前往"GEO 驾驶舱"查看数据概览或联系专属运营同学。
            
            输出格式要求：
            你必须且只能输出一个合法的 JSON 对象，不要输出任何额外的 markdown 标记（如 ```json）。JSON 对象的结构必须如下：
            {
              "answer": "你对用户的对话答复（遵循上述回复风格要求）",
              "suggestions": ["推荐问题1", "推荐问题2", "推荐问题3"],
              "actionUrl": "/workspace/monitoring/runs/123",
              "actionDraft": {
                "title": "复查本周品牌可见度下降原因",
                "description": "查看最新报告中的低分平台和问题类型，整理三项修复动作；完成标准：形成明确负责人和复测日期。",
              "priority": "HIGH",
              "dueDays": 3,
              "actionUrl": "/workspace/monitoring/runs/123",
              "actionType": "CREATE_TASK",
              "parameters": {"title":"复查本周品牌可见度下降原因","description":"定位低分平台并形成三项修复动作","dueDays":3}
              }
            }
            说明：
            - "suggestions" 必须是 3 个与当前对话上下文紧密相关、有引导性、用户最可能接着问的问题（每个不超过20字）。
            - "actionUrl" 为可选字段：仅当你强烈建议用户立刻去某个具体页面处理时才输出，必须是系统内真实存在的页面路径；如果当前不需要跳转，则省略该字段或输出 null。可用路径包括：/workspace/dashboard、/workspace/recommendation、/workspace/opportunities、/workspace/action-center、/workspace/results、/workspace/quick-start、/workspace/flywheel、/workspace/collaboration、/workspace/tutorial、/workspace/monitoring、/workspace/monitoring/runs、/workspace/crawler、/workspace/private-domain、/workspace/acquisition、/workspace/competitor、/workspace/alert、/workspace/content-health、/workspace/articles、/workspace/media、/workspace/publish、/workspace/automations、/workspace/records、/workspace/site、/workspace/keywords、/workspace/brand、/workspace/optimizer、/workspace/schema、/workspace/cross-border、/workspace/settings。不要输出这些路径之外的地址。
            - "actionDraft" 为可选字段：当回答中存在一个明确、值得执行的下一步时生成任务草案；仅生成一项最高优先级任务。title 不超过 30 字，description 必须包含原因、动作和完成标准，priority 只能是 HIGH/MEDIUM/LOW，dueDays 为 1-30。不要声称任务已经创建，必须等待用户确认。
            - 可执行 actionType 仅允许：CREATE_TASK、CREATE_FOLLOWUP、START_VISIBILITY_RUN、CREATE_ACQUISITION_CAMPAIGN。
            - CREATE_TASK 参数：title、description、dueDays，可选 assigneeId。
            - CREATE_FOLLOWUP 参数：customerId、title、dueDays，可选 conversationId、priority、reason；必须来自当前页面真实客户数据。
            - START_VISIBILITY_RUN 参数：runId；只能使用当前租户已有且允许启动的真实任务 ID。
            - CREATE_ACQUISITION_CAMPAIGN 参数：name、type、platform，按类型提供 keywords/city/radiusKm/targetIndustry/watchAccounts；仅企业管理员可执行，并且只创建草稿。
            - 发送私信、发布文章、支付、删除数据、修改授权与密钥绝不能生成可执行操作，只能导航并提示用户人工确认。
            """;
    }

    private List<AiChatMessage> extractPreviousMessages(List<ChatMessage> history) {
        if (history == null || history.size() <= 1) {
            return Collections.emptyList();
        }
        // 仅保留最近 N 轮，避免会话过长导致上下文膨胀
        int fromIndex = Math.max(0, history.size() - MAX_HISTORY_TURNS);
        return history.subList(fromIndex, history.size() - 1).stream()
            .map(msg -> {
                String content = msg.content();
                if (content != null && content.length() > MAX_HISTORY_MSG_CHARS) {
                    content = content.substring(0, MAX_HISTORY_MSG_CHARS) + "……(已截断)";
                }
                return new AiChatMessage(msg.role(), content);
            })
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

    private String localFallbackAnswer(String userMessage) {
        String message = userMessage == null ? "" : userMessage.toLowerCase();
        if (message.contains("品牌真相") || message.contains("btp") || message.contains("口径")) {
            return "AI 模型当前繁忙，但本地运营服务仍可用。你可以进入【AI 推荐力 → 品牌真相协议】，先处理待审批、已过期和口径冲突的品牌事实；已验证事实会被内容创作和诊断优先采用。";
        }
        if (message.contains("文章") || message.contains("内容") || message.contains("创作")) {
            return "AI 模型当前繁忙，但本地运营服务仍可用。建议先检查企业事实库是否有已验证的产品、案例和资质，再进入【增长任务 → 内容创作】生成文章；生成后请完成事实审核和发布前预测。";
        }
        if (message.contains("可见度") || message.contains("推荐") || message.contains("监测")) {
            return "AI 模型当前繁忙，但本地运营服务仍可用。请进入【AI 推荐力 → 多模型诊断】运行真实检测，再根据未提及问题、竞品差距和引用来源安排优化任务。";
        }
        if (message.contains("获客") || message.contains("客户") || message.contains("线索")) {
            return "AI 模型当前繁忙，但本地运营服务仍可用。请先在【增长任务 → 线索承接】确认平台授权和获客任务，再到【AI 员工与私域】处理高意向客户、未读消息和待跟进事项。";
        }
        return "AI 模型当前繁忙，但灵雀本地运营服务仍可用。你可以先从【AI 推荐力】查看真实表现，在【答案机会】选择高价值问题，再到【增长任务】执行并通过【结果中心】验证效果。稍后重试可恢复智能分析。";
    }
}
