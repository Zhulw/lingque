package com.lingque.geo.assistant.controller;

import com.lingque.geo.assistant.dto.ChatReply;
import com.lingque.geo.assistant.dto.ChatRequest;
import com.lingque.geo.assistant.service.DeepSeekAssistantService;
import com.lingque.geo.assistant.service.AssistantProactiveSuggestionService;
import com.lingque.geo.assistant.service.AssistantSessionService;
import com.lingque.geo.assistant.service.AssistantFeedbackService;
import com.lingque.geo.assistant.service.AssistantActionService;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/assistant")
public class AssistantController {

    private final DeepSeekAssistantService assistantService;
    private final AssistantProactiveSuggestionService suggestionService;
    private final AssistantSessionService sessionService;
    private final TenantGuard tenantGuard;
    private final AssistantFeedbackService feedbackService;
    private final AssistantActionService actionService;

    public AssistantController(DeepSeekAssistantService assistantService,
                               AssistantProactiveSuggestionService suggestionService,
                               AssistantSessionService sessionService,
                               TenantGuard tenantGuard,
                               AssistantFeedbackService feedbackService,
                               AssistantActionService actionService) {
        this.assistantService = assistantService;
        this.suggestionService = suggestionService;
        this.sessionService = sessionService;
        this.tenantGuard = tenantGuard;
        this.feedbackService = feedbackService;
        this.actionService = actionService;
    }

    @PostMapping("/chat")
    public ApiResponse<ChatReply> chat(@Valid @RequestBody ChatRequest request) {
        return ApiResponse.ok(assistantService.chat(request.getSessionId(), request.getMessage(),
                request.getPageUrl(), request.getPageTitle(), request.getPageData()));
    }

    private String generateReply(String message) {
        String lower = message.toLowerCase();
        if (lower.contains("飞轮") || lower.contains("flywheel") || lower.contains("健康分")) {
            return "飞轮引擎是平台核心的 7 阶段自动化 GEO 运营闭环：监测发现 → 诊断分析 → 优化生成 → 发布分发 → 验证回溯 → 预警报告 → 回到监测。\n\n你可以去左侧菜单的【飞轮引擎】页面查看当前全域健康得分和各阶段状态。开启 Autopilot 后系统会全自动流转七个节点。\n\n如果健康分偏低，建议从小到大逐步推进：先从监测入手跑一轮 AI 可见度检测，然后根据诊断策略生成内容，发布到 AI 可抓取的信源库。";
        }
        if (lower.contains("额度") || lower.contains("套餐")) {
            return "你可以去左侧菜单的【套餐与额度】页面查看当前套餐、余额和各项额度使用情况。如果额度不够，可以先充值再升级套餐。";
        }
        if (lower.contains("竞品") || lower.contains("对标") || lower.contains("竞争对手")) {
            return "你可以去左侧菜单的【竞品情报】页面添加竞品并进行对标分析。支持查看可见度柱状图对比和多维雷达图，还能用 AI 分析内容差距。";
        }
        if (lower.contains("预警") || lower.contains("告警") || lower.contains("异常")) {
            return "你可以去左侧菜单的【AI 预警】页面创建预警规则。系统会在品牌可见度、提及率等指标异常时自动触发通知，支持 HIGH/MEDIUM/LOW 三个等级。";
        }
        if (lower.contains("健康") || lower.contains("评分") || lower.contains("审计")) {
            return "你可以去左侧菜单的【内容健康】页面审计文章的 AI 搜索友好度。系统会从结构化、权威性、实体清晰度、问答匹配、时效性五个维度给出评分和改进建议。";
        }
        if (lower.contains("schema") || lower.contains("结构化") || lower.contains("标记")) {
            return "你可以去左侧菜单的【Schema 工具】页面生成 JSON-LD 结构化数据标记，帮助 AI 引擎更好地理解您的内容语义，提升被引用的概率。";
        }
        if (lower.contains("跨境") || lower.contains("海外") || lower.contains("多语言") || lower.contains("出海")) {
            return "你可以去左侧菜单的【跨境 GEO】页面配置目标市场并发起多语言 AI 可见度检测，了解品牌在海外 AI 搜索引擎中的表现。";
        }
        if (lower.contains("知识图谱")) {
            return "知识图谱页汇聚了品牌、产品、客群与关键词之间的关联关系，帮助您快速洞察 GEO 内容策略的切入点。";
        }
        if (lower.contains("客群") || lower.contains("客户")) {
            return "系统已为您筛选出当前热度最高的核心客群，您可以在“核心客群”面板查看详细画像与竞争指数。";
        }
        if (lower.contains("geo") || lower.contains("方案")) {
            return "一份完整的 GEO 方案通常包括：目标关键词挖掘、E-E-A-T 内容规划、媒体资源匹配与持续监测优化。您可以从“关键词与问题”模块开始。";
        }
        if (lower.contains("可见度") || lower.contains("搜索") || lower.contains("排名")) {
            return "提升品牌可见度可以从关键词覆盖、优质内容产出、外链与社媒信号三方面入手，建议先去左侧菜单的【AI 可见度】跑一轮检测。";
        }
        if (lower.contains("创建文章") || lower.contains("写文章") || lower.contains("内容工坊")) {
            return "你可以去左侧菜单的【内容工坊】页面创建文章。我可以帮您生成文章标题和大纲，您只需要告诉我主题或关键词即可。";
        }
        return "收到您的问题：\"" + message + "\"。我这边正在学习更多运营知识，建议您先去\"GEO 驾驶舱\"查看数据概览，或联系运营同学获取一对一指导。";
    }

    @GetMapping("/suggestions")
    public ApiResponse<List<AssistantProactiveSuggestionService.Suggestion>> getProactiveSuggestions() {
        return ApiResponse.ok(suggestionService.generateProactiveSuggestions());
    }

    @GetMapping("/briefing")
    public ApiResponse<AssistantProactiveSuggestionService.Briefing> getBriefing() {
        return ApiResponse.ok(suggestionService.generateBriefing());
    }

    /**
     * 清空指定会话的多轮上下文，便于用户开启全新话题。
     */
    @PostMapping("/session/clear")
    public ApiResponse<Map<String, Boolean>> clearSession(@RequestBody(required = false) Map<String, String> body) {
        Long tenantId = tenantGuard.requireTenantId();
        String sessionId = body != null ? body.get("sessionId") : null;
        boolean cleared = sessionService.clearSession(tenantId, sessionId);
        return ApiResponse.ok(Map.of("cleared", cleared));
    }

    @PostMapping("/feedback")
    public ApiResponse<Map<String, Boolean>> feedback(@RequestBody AssistantFeedbackService.FeedbackRequest request) {
        feedbackService.save(request);
        return ApiResponse.ok(Map.of("saved", true));
    }

    @PostMapping("/actions/execute")
    public ApiResponse<Map<String, Object>> executeAction(@RequestBody Map<String, Object> body) {
        Object value = body == null ? null : body.get("draftId");
        if (value == null) throw new com.lingque.geo.common.exception.BizException("缺少操作草案编号");
        try {
            return ApiResponse.ok(actionService.execute(Long.parseLong(String.valueOf(value))));
        } catch (NumberFormatException error) {
            throw new com.lingque.geo.common.exception.BizException("操作草案编号格式不正确");
        }
    }
}
