package com.lingque.geo.assistant.controller;

import com.lingque.geo.assistant.dto.ChatReply;
import com.lingque.geo.assistant.dto.ChatRequest;
import com.lingque.geo.assistant.service.DeepSeekAssistantService;
import com.lingque.geo.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 运营指导智能体接口
 * <p>
 * 已接入 DeepSeek。当配置了 {@code deepseek.api-key} 时优先调用 DeepSeek API；
 * 未配置时回退到本地关键词 mock 答复，方便本地无 key 调试。
 */
@RestController
@RequestMapping("/assistant")
public class AssistantController {

    private final DeepSeekAssistantService deepSeekAssistantService;

    public AssistantController(DeepSeekAssistantService deepSeekAssistantService) {
        this.deepSeekAssistantService = deepSeekAssistantService;
    }

    @PostMapping("/chat")
    public ApiResponse<ChatReply> chat(@Valid @RequestBody ChatRequest request) {
        String message = request.getMessage();
        String reply = deepSeekAssistantService.available()
            ? deepSeekAssistantService.chat(message)
            : generateReply(message);
        return ApiResponse.ok(new ChatReply(reply));
    }

    private String generateReply(String message) {
        String lower = message.toLowerCase();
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
            return "提升品牌可见度可以从关键词覆盖、优质内容产出、外链与社媒信号三方面入手，建议先跑一轮 AI 可见度检测。";
        }
        return "收到您的问题：“" + message + "”。我这边正在学习更多运营知识，建议您先去“GEO 驾驶舱”查看数据概览，或联系运营同学获取一对一指导。";
    }
}
