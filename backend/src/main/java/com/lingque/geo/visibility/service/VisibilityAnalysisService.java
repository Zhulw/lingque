package com.lingque.geo.visibility.service;

import com.lingque.geo.visibility.analyzer.BrandMentionAnalyzer;
import com.lingque.geo.visibility.analyzer.CompetitorMentionAnalyzer;
import com.lingque.geo.visibility.analyzer.RecommendationAnalyzer;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.visibility.dto.VisibilityTestRequest;
import com.lingque.geo.visibility.dto.VisibilityTestResult;
import com.lingque.geo.visibility.scoring.VisibilityScoreService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class VisibilityAnalysisService {

    private final AiGateway aiGateway;
    private final BrandMentionAnalyzer brandMentionAnalyzer;
    private final CompetitorMentionAnalyzer competitorMentionAnalyzer;
    private final RecommendationAnalyzer recommendationAnalyzer;
    private final VisibilityScoreService visibilityScoreService;
    private final TenantGuard tenantGuard;

    public VisibilityAnalysisService(
            AiGateway aiGateway,
            BrandMentionAnalyzer brandMentionAnalyzer,
            CompetitorMentionAnalyzer competitorMentionAnalyzer,
            RecommendationAnalyzer recommendationAnalyzer,
            VisibilityScoreService visibilityScoreService,
            TenantGuard tenantGuard
    ) {
        this.aiGateway = aiGateway;
        this.brandMentionAnalyzer = brandMentionAnalyzer;
        this.competitorMentionAnalyzer = competitorMentionAnalyzer;
        this.recommendationAnalyzer = recommendationAnalyzer;
        this.visibilityScoreService = visibilityScoreService;
        this.tenantGuard = tenantGuard;
    }

    public VisibilityTestResult test(VisibilityTestRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        AiChatResponse chatResult = aiGateway.invoke(
                tenantId,
                AiScenario.VISIBILITY,
                new AiChatRequest(
                        buildSystemPrompt(),
                        buildUserPrompt(request),
                        Map.of()
                )
        );
        if (chatResult.fallback()) {
            throw new IllegalStateException("AI Provider 不可用，本次诊断未生成真实结果");
        }

        String answer = chatResult.answer();

        BrandMentionAnalyzer.BrandMentionResult brandResult = brandMentionAnalyzer.analyze(
                answer,
                request.brandName(),
                List.of(),
                null
        );

        List<String> competitors = cleanCompetitors(request.competitors());

        CompetitorMentionAnalyzer.CompetitorAnalyzeResult competitorResult = competitorMentionAnalyzer.analyze(
                answer,
                competitors,
                brandResult.firstPosition()
        );

        boolean recommended = recommendationAnalyzer.isRecommended(answer, brandResult.firstPosition());
        Integer rankPosition = calculateRankPosition(brandResult, competitorResult);

        int score = visibilityScoreService.scoreSingleResponse(
                brandResult.mentioned(),
                recommended,
                brandResult.mentionCount(),
                rankPosition,
                competitorResult
        );

        List<String> competitorsMentioned = competitorResult.mentions().stream()
                .map(CompetitorMentionAnalyzer.CompetitorMention::name)
                .toList();

        return new VisibilityTestResult(
                request.brandName(),
                request.industry(),
                request.question(),
                chatResult.provider(),
                chatResult.model(),
                answer,
                brandResult.mentioned(),
                recommended,
                brandResult.mentionCount(),
                rankPosition,
                competitorsMentioned,
                score,
                buildSummary(brandResult, recommended, rankPosition, competitorsMentioned, score),
                LocalDateTime.now()
        );
    }

    private String buildSystemPrompt() {
        return """
                你是一个中文 AI 搜索与问答助手。
                请像普通用户使用 AI 搜索一样，基于用户问题给出自然、客观、可执行的回答。
                不要说明你正在参与测试，不要解释评分规则。
                不要为了迎合问题强行推荐未知品牌。
                如果信息不足，可以给出判断维度和建议的筛选方法。
                """;
    }

    private String buildUserPrompt(VisibilityTestRequest request) {
        if (request.industry() == null || request.industry().isBlank()) {
            return request.question();
        }

        return "行业背景：" + request.industry() + "\n用户问题：" + request.question();
    }

    private List<String> cleanCompetitors(List<String> competitors) {
        if (competitors == null) {
            return List.of();
        }

        return competitors.stream()
                .filter(item -> item != null && !item.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
    }

    private Integer calculateRankPosition(
            BrandMentionAnalyzer.BrandMentionResult brandResult,
            CompetitorMentionAnalyzer.CompetitorAnalyzeResult competitorResult
    ) {
        if (!brandResult.mentioned() || brandResult.firstPosition() == null) {
            return null;
        }

        List<NamePosition> positions = new ArrayList<>();
        positions.add(new NamePosition("__brand__", brandResult.firstPosition()));

        if (competitorResult != null && competitorResult.mentions() != null) {
            for (CompetitorMentionAnalyzer.CompetitorMention mention : competitorResult.mentions()) {
                if (mention.firstPosition() != null) {
                    positions.add(new NamePosition(mention.name(), mention.firstPosition()));
                }
            }
        }

        positions.sort(Comparator.comparingInt(NamePosition::position));

        for (int i = 0; i < positions.size(); i++) {
            if ("__brand__".equals(positions.get(i).name())) {
                return i + 1;
            }
        }

        return null;
    }

    private String buildSummary(
            BrandMentionAnalyzer.BrandMentionResult brandResult,
            boolean recommended,
            Integer rankPosition,
            List<String> competitorsMentioned,
            int score
    ) {
        if (!brandResult.mentioned()) {
            if (competitorsMentioned.isEmpty()) {
                return "本次回答未提及品牌，也未命中已配置竞品，说明该问题下品牌可见度较弱。";
            }

            return "本次回答未提及品牌，但提到了竞品：" + String.join("、", competitorsMentioned)
                    + "。该问题属于高优先级优化场景。";
        }

        StringBuilder builder = new StringBuilder();
        builder.append("本次回答已提及品牌，提及次数为 ")
                .append(brandResult.mentionCount())
                .append(" 次");

        if (rankPosition != null) {
            builder.append("，在品牌与竞品的出现顺位中排名第 ")
                    .append(rankPosition)
                    .append(" 位");
        }

        builder.append(recommended ? "，并出现推荐倾向" : "，但推荐倾向不明显");

        if (!competitorsMentioned.isEmpty()) {
            builder.append("。同时提及竞品：")
                    .append(String.join("、", competitorsMentioned));
        }

        builder.append("。本次可见度评分为 ")
                .append(score)
                .append(" 分。");

        return builder.toString();
    }

    private record NamePosition(String name, int position) {
    }
}
