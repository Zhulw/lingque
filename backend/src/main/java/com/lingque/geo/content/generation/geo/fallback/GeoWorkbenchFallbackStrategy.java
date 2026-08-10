package com.lingque.geo.content.generation.geo.fallback;

import com.lingque.geo.ai.fallback.AiFallbackRegistry;
import com.lingque.geo.ai.fallback.AiFallbackStrategy;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * GEO 竞争力工作台降级策略。
 *
 * <p>当所有 AI Provider 均不可用（如未配置 API Key）时，返回本地模拟的
 * 引用分诊断 / 引用模拟 / 结构增强结果，保证工作台链路完整可用，
 * 并在结果中提示用户配置 API Key 以获得真实诊断。
 */
@Component
public class GeoWorkbenchFallbackStrategy implements AiFallbackStrategy {

    private final AiFallbackRegistry fallbackRegistry;
    @Value("${lingque.features.simulated-ai-fallback-enabled:false}")
    private boolean simulatedFallbackEnabled;

    public GeoWorkbenchFallbackStrategy(AiFallbackRegistry fallbackRegistry) {
        this.fallbackRegistry = fallbackRegistry;
    }

    @PostConstruct
    public void register() {
        if (simulatedFallbackEnabled) fallbackRegistry.register(AiScenario.GEO_WORKBENCH, this);
    }

    @Override
    public AiChatResponse fallback(AiChatRequest request) {
        String userPrompt = request.userPrompt() == null ? "" : request.userPrompt();
        String action = request.params() == null ? "" : String.valueOf(request.params().getOrDefault("action", ""));
        String answer;
        if ("enhance".equals(action)) {
            answer = enhanceFallback(userPrompt);
        } else if ("evaluate".equals(action)) {
            answer = evaluateFallback();
        } else {
            answer = simulateFallback();
        }
        return AiChatResponse.fallback("local", answer);
    }

    /** 引用分诊断兜底 */
    private String evaluateFallback() {
        return """
                {
                  "overallScore": 62,
                  "citationScore": 60,
                  "mentionScore": 58,
                  "factualityScore": 65,
                  "structureScore": 68,
                  "issues": [
                    {"type":"STRUCTURE","severity":"medium","title":"缺少置顶核心结论（TL;DR）","suggestion":"在正文开头用一段话概括文章核心结论，便于 AI 快速提取。"},
                    {"type":"CITE_SOURCE","severity":"medium","title":"数据与信源支撑不足","suggestion":"补充关键数据、来源链接与统计口径，增强可验证性。"},
                    {"type":"ANSWER_DIRECTNESS","severity":"low","title":"缺乏直接回答式问答","suggestion":"在正文末尾增加 FAQ 模块，直接命中用户常见搜索问题。"}
                  ],
                  "strengths": ["主题聚焦明确", "具备一定的结构化基础"],
                  "summary": "本文为基础评分（本地降级诊断）。当前未配置 AI Provider API Key，以上为模拟结果，请配置后重新诊断获取真实引用分评估。"
                }
                """;
    }

    /** 多模型引用模拟兜底 */
    private String simulateFallback() {
        return """
                {
                  "cited": true,
                  "likelihood": "medium",
                  "score": 65,
                  "summary": "基于当前内容结构，有一定概率被引用（本地降级模拟）。当前未配置 AI Provider API Key，请配置后重新模拟获取该模型的真实判断。",
                  "quotes": ["文章对主题给出了明确的结论性表述"],
                  "suggestions": ["增加置顶 TL;DR 结论", "补充数据表格与 FAQ", "加入 JSON-LD 结构化标记"],
                  "mentionType": "indirect"
                }
                """;
    }

    /** 结构增强兜底 */
    private String enhanceFallback(String userPrompt) {
        String body = extractBody(userPrompt);
        String enhanced = (body == null || body.isBlank())
                ? "> **TL;DR** 本文为本地降级增强结果，请配置 AI Provider 后重新增强。"
                : "> **TL;DR** 当前内容为本地降级增强（未配置 AI Provider API Key），请在配置后重新生成以获得真实结构化增强。\n\n"
                + body;
        return """
                {
                  "enhancedContent": "%s",
                  "schemaJson": null,
                  "addedModules": ["TLDR"]
                }
                """.formatted(escapeJson(enhanced));
    }

    private String extractBody(String userPrompt) {
        int idx = userPrompt.indexOf("文章正文：");
        if (idx < 0) {
            return null;
        }
        String rest = userPrompt.substring(idx + "文章正文：".length());
        int nl = rest.indexOf('\n');
        String body = nl > 0 ? rest.substring(nl + 1) : rest;
        return body.trim();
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
