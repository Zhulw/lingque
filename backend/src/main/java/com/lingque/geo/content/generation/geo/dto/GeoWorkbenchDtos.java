package com.lingque.geo.content.generation.geo.dto;

import java.util.List;

/**
 * GEO 竞争力工作台 DTO。
 *
 * <p>引用分诊断（evaluate）、多模型引用模拟（simulateCitation）、结构化组件增强注入（enhance）
 * 三个接口的请求与响应模型。
 */
public final class GeoWorkbenchDtos {

    private GeoWorkbenchDtos() {
    }

    // ===== 请求 =====

    /** 引用分诊断请求 */
    public record GeoEvaluateRequest(
            String content,
            String title,
            List<String> targetKeywords,
            String searchIntent,
            String brandName
    ) {
    }

    /** 多模型引用模拟请求 */
    public record GeoSimulateCitationRequest(
            String content,
            String title,
            String provider
    ) {
    }

    /** 结构化组件增强注入请求 */
    public record GeoEnhanceRequest(
            String content,
            String title,
            List<String> enhancementTypes
    ) {
    }

    // ===== 响应 =====

    /** 单条问题项 */
    public record GeoIssue(
            String type,
            String severity,
            String title,
            String suggestion
    ) {
    }

    /** 引用分诊断结果 */
    public record GeoEvaluationResult(
            int overallScore,
            int citationScore,
            int mentionScore,
            int factualityScore,
            int structureScore,
            List<GeoIssue> issues,
            List<String> strengths,
            String summary
    ) {
    }

    /** 单模型引用模拟结果 */
    public record GeoCitationSimulationResult(
            String provider,
            boolean cited,
            String likelihood,
            int score,
            String summary,
            List<String> quotes,
            List<String> suggestions,
            String mentionType
    ) {
    }

    /** 结构增强注入结果 */
    public record GeoEnhancementResult(
            String enhancedContent,
            String schemaJson,
            List<String> addedModules
    ) {
    }
}
