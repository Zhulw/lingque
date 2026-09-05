package com.lingque.geo.content.generation.geo.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.content.generation.geo.dto.GeoWorkbenchDtos.GeoCitationSimulationResult;
import com.lingque.geo.content.generation.geo.dto.GeoWorkbenchDtos.GeoEnhanceRequest;
import com.lingque.geo.content.generation.geo.dto.GeoWorkbenchDtos.GeoEnhancementResult;
import com.lingque.geo.content.generation.geo.dto.GeoWorkbenchDtos.GeoEvaluateRequest;
import com.lingque.geo.content.generation.geo.dto.GeoWorkbenchDtos.GeoEvaluationResult;
import com.lingque.geo.content.generation.geo.dto.GeoWorkbenchDtos.GeoIssue;
import com.lingque.geo.content.generation.geo.dto.GeoWorkbenchDtos.GeoSimulateCitationRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * GEO 竞争力工作台服务。
 *
 * <p>提供引用分诊断、多模型引用模拟、结构化组件增强注入三个能力，
 * 统一通过 {@link AiGateway} 调用大模型，所有接口均要求租户上下文。
 */
@Service
public class GeoWorkbenchService {

    private static final Logger log = LoggerFactory.getLogger(GeoWorkbenchService.class);

    private final AiGateway aiGateway;
    private final TenantGuard tenantGuard;
    private final ObjectMapper objectMapper;

    public GeoWorkbenchService(AiGateway aiGateway, TenantGuard tenantGuard, ObjectMapper objectMapper) {
        this.aiGateway = aiGateway;
        this.tenantGuard = tenantGuard;
        this.objectMapper = objectMapper;
    }

    /**
     * 引用分诊断：评估文章被 AI 大模型引用/推荐的可能性，输出多维度评分与问题建议。
     */
    public GeoEvaluationResult evaluate(GeoEvaluateRequest request) {
        tenantGuard.requireTenantId();
        String content = trim(request.content());
        if (content.isEmpty()) {
            throw new BizException("请提供需要诊断的文章正文");
        }
        String title = firstLine(request.title());
        // 品牌名称由当前租户的真实品牌档案传入；缺失时留空，避免用占位词污染诊断上下文。
        String brand = hasText(request.brandName()) ? request.brandName().trim() : "";
        String keywords = request.targetKeywords() == null || request.targetKeywords().isEmpty()
                ? "（未提供）"
                : String.join("、", request.targetKeywords());
        String intent = hasText(request.searchIntent()) ? request.searchIntent() : "informational";

        String system = """
                你是 GEO（Generative Engine Optimization，生成式引擎优化）引用分诊断专家。
                你的任务：评估一篇文章被 AI 大模型（如 ChatGPT、DeepSeek、文心一言、通义千问等）在回答用户搜索问题时引用和推荐的可能性，并给出可执行的改进建议。
                请严格按照 JSON 格式输出，不要输出任何额外文字或 markdown 代码块。
                JSON 结构：
                {
                  "overallScore": 0到100的整数（综合引用分）,
                  "citationScore": 0到100的整数（引用能力：结论清晰度、数据支撑、权威信源）,
                  "mentionScore": 0到100的整数（品牌提及与可见度）,
                  "factualityScore": 0到100的整数（事实准确性与可验证性）,
                  "structureScore": 0到100的整数（结构化程度：标题层级、列表、表格、FAQ）,
                  "issues": [
                    {"type":"CITE_SOURCE|DATA_EVIDENCE|BRAND_MENTION|STRUCTURE|ANSWER_DIRECTNESS|RISK","severity":"high|medium|low","title":"问题简述","suggestion":"具体可执行的修改建议"}
                  ],
                  "strengths": ["文章做得好的地方，2-4条"],
                  "summary": "一段话总体评价"
                }
                诊断原则：给出有信息量的具体诊断，避免空泛。issues 至少 2 条，最多 8 条。
                """;

        String user = """
                品牌名称：%s
                目标关键词：%s
                用户搜索意图：%s
                文章标题：%s
                文章正文：
                %s
                """.formatted(brand, keywords, intent, title, truncate(content, 12000));

        Map<String, Object> parsed = chatJson(system, user, null, "evaluate");
        return new GeoEvaluationResult(
                intVal(parsed, "overallScore", 0),
                intVal(parsed, "citationScore", 0),
                intVal(parsed, "mentionScore", 0),
                intVal(parsed, "factualityScore", 0),
                intVal(parsed, "structureScore", 0),
                issueList(parsed.get("issues")),
                stringList(parsed.get("strengths")),
                strVal(parsed, "summary", "")
        );
    }

    /**
     * 多模型引用模拟：让指定大模型扮演答案引擎，判断是否会引用该文章。
     */
    public GeoCitationSimulationResult simulateCitation(GeoSimulateCitationRequest request) {
        tenantGuard.requireTenantId();
        String content = trim(request.content());
        if (content.isEmpty()) {
            throw new BizException("请提供需要模拟的文章正文");
        }
        String provider = hasText(request.provider()) ? request.provider().trim() : "deepseek";
        String title = firstLine(request.title());

        String system = """
                现在你将扮演"AI 搜索答案引擎"。有一个用户正在搜索与该文章主题相关的信息，系统将这篇文章作为候选答案提供给你。
                请你像真实的大模型助手一样判断：你是否会引用/采纳这篇文章的内容来回答用户？
                请从内容相关性、结论明确性、事实依据、品牌可信度、结构化程度等维度评估。
                请严格按照 JSON 格式输出，不要输出任何额外文字或 markdown 代码块。
                JSON 结构：
                {
                  "cited": true或false（是否决定引用这篇文章）,
                  "likelihood": "high|medium|low"（引用可能性）,
                  "score": 0到100的整数,
                  "summary": "一段话说明你会不会引用以及原因",
                  "quotes": ["如果引用，可能引用的原文片段，1-3条"],
                  "suggestions": ["让这篇文章更容易被引用的改进建议，2-4条"],
                  "mentionType": "direct|indirect|none"（direct=直接引用，indirect=间接提及，none=不提及）
                }
                """;

        String user = """
                文章标题：%s
                文章正文：
                %s
                """.formatted(title, truncate(content, 12000));

        Map<String, Object> parsed = chatJson(system, user, provider, "simulate");
        return new GeoCitationSimulationResult(
                provider,
                boolVal(parsed, "cited", false),
                strVal(parsed, "likelihood", "low"),
                intVal(parsed, "score", 0),
                strVal(parsed, "summary", ""),
                stringList(parsed.get("quotes")),
                stringList(parsed.get("suggestions")),
                strVal(parsed, "mentionType", "none")
        );
    }

    /**
     * 结构化组件增强注入：为文章注入 TLDR / 数据表 / 直接回答 / Schema 等组件。
     */
    public GeoEnhancementResult enhance(GeoEnhanceRequest request) {
        tenantGuard.requireTenantId();
        String content = trim(request.content());
        if (content.isEmpty()) {
            throw new BizException("请提供需要增强的文章正文");
        }
        List<String> types = request.enhancementTypes() == null || request.enhancementTypes().isEmpty()
                ? List.of("TLDR", "FACT_TABLE", "DIRECT_QA")
                : request.enhancementTypes();
        String title = firstLine(request.title());

        String system = """
                你是 GEO（生成式引擎优化）内容结构工程师。你的任务：在不改变文章原意与主体内容的前提下，为文章注入指定的结构化组件，提升文章被 AI 大模型引用与推荐的效率。
                请严格按照 JSON 格式输出，不要输出任何额外文字或 markdown 代码块。
                JSON 结构：
                {
                  "enhancedContent": "注入组件后的完整文章，使用 Markdown 格式（保留原标题与原有正文）：
                    TLDR 组件放在文章最前面，格式：> **TL;DR** 一两句话概括文章核心结论；
                    FACT_TABLE 组件放在正文数据密集处，格式为 markdown 表格（表头+2-5行关键数据）；
                    DIRECT_QA 组件放在正文末尾，格式为 H2 '常见问题' + 3-5 个 Q&A（H3 问题 + 一段话回答）；
                    SCHEMA 组件不写入正文",
                  "schemaJson": "如需生成 JSON-LD（Article 或 FAQPage），输出 JSON-LD 字符串；不需要则为 null",
                  "addedModules": ["实际注入的组件名，如 TLDR、FACT_TABLE、DIRECT_QA、SCHEMA"]
                }
                注意：enhancedContent 必须完整包含原有正文内容（可适度重排/润色），不得截断或丢失原信息。
                """;

        String user = """
                需要注入的组件类型（可多选）：%s
                文章标题：%s
                文章正文：
                %s
                """.formatted(String.join("、", types), title, truncate(content, 12000));

        Map<String, Object> parsed = chatJson(system, user, null, "enhance");
        String enhanced = strVal(parsed, "enhancedContent", "");
        if (enhanced.isEmpty()) {
            enhanced = content;
        }
        String schemaJson = parsed.get("schemaJson") == null ? null : String.valueOf(parsed.get("schemaJson"));
        return new GeoEnhancementResult(enhanced, schemaJson, stringList(parsed.get("addedModules")));
    }

    // ===== 内部工具 =====

    private Map<String, Object> chatJson(String system, String user, String preferredProvider, String action) {
        long tenantId = tenantGuard.requireTenantId();
        AiChatResponse response;
        try {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("temperature", 0.3);
            params.put("action", action);
            AiChatRequest request = new AiChatRequest(system, user, params);
            if (hasText(preferredProvider)) {
                response = aiGateway.invoke(tenantId, AiScenario.GEO_WORKBENCH, request, preferredProvider);
            } else {
                response = aiGateway.invoke(tenantId, AiScenario.GEO_WORKBENCH, request);
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.warn("GEO 工作台 AI 调用失败: {}", e.getMessage());
            throw new BizException("AI 调用失败：" + e.getMessage() + "。请确认已配置对应模型 API Key 且额度充足。");
        }
        if (response == null || !hasText(response.answer())) {
            throw new BizException("AI 未返回有效结果，请重试");
        }
        return parseJson(response.answer());
    }

    private Map<String, Object> parseJson(String answer) {
        String text = answer == null ? "" : answer.trim();
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            try {
                return objectMapper.readValue(text.substring(start, end + 1), new TypeReference<Map<String, Object>>() {});
            } catch (Exception ignored) {
                // fall through
            }
        }
        throw new BizException("AI 返回内容格式异常，请重试");
    }

    private List<GeoIssue> issueList(Object raw) {
        List<GeoIssue> issues = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> m) {
                    issues.add(new GeoIssue(
                            strVal(m, "type", "GENERAL"),
                            strVal(m, "severity", "medium"),
                            strVal(m, "title", "待优化点"),
                            strVal(m, "suggestion", "")
                    ));
                }
            }
        }
        return issues;
    }

    private List<String> stringList(Object raw) {
        List<String> result = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                if (item != null) {
                    result.add(String.valueOf(item));
                }
            }
        }
        return result;
    }

    private String strVal(Map<?, ?> map, String key, String fallback) {
        Object v = map.get(key);
        return v == null ? fallback : String.valueOf(v);
    }

    private int intVal(Map<?, ?> map, String key, int fallback) {
        Object v = map.get(key);
        if (v instanceof Number n) {
            return n.intValue();
        }
        if (v != null) {
            try {
                return (int) Math.round(Double.parseDouble(String.valueOf(v).trim()));
            } catch (NumberFormatException ignored) {
                // fall through
            }
        }
        return fallback;
    }

    private boolean boolVal(Map<?, ?> map, String key, boolean fallback) {
        Object v = map.get(key);
        if (v instanceof Boolean b) {
            return b;
        }
        if (v != null) {
            String s = String.valueOf(v).trim().toLowerCase(Locale.ROOT);
            return "true".equals(s) || "yes".equals(s) || "1".equals(s);
        }
        return fallback;
    }

    private String firstLine(String text) {
        if (!hasText(text)) {
            return "";
        }
        int idx = text.indexOf('\n');
        return (idx > 0 ? text.substring(0, idx) : text).trim();
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() > max ? text.substring(0, max) : text;
    }

    private String trim(String text) {
        return text == null ? "" : text.trim();
    }

    private boolean hasText(String text) {
        return text != null && !text.trim().isEmpty();
    }
}
