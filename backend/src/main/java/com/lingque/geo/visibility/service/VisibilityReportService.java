package com.lingque.geo.visibility.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.visibility.dto.VisibilityRunReportResponse;
import com.lingque.geo.visibility.entity.VisibilityApiUsage;
import com.lingque.geo.visibility.entity.VisibilityCompetitorMention;
import com.lingque.geo.visibility.entity.VisibilityResponse;
import com.lingque.geo.visibility.entity.VisibilityRun;
import com.lingque.geo.visibility.entity.VisibilitySource;
import com.lingque.geo.visibility.mapper.VisibilityApiUsageMapper;
import com.lingque.geo.visibility.mapper.VisibilityCompetitorMentionMapper;
import com.lingque.geo.visibility.mapper.VisibilityResponseMapper;
import com.lingque.geo.visibility.mapper.VisibilityRunMapper;
import com.lingque.geo.visibility.mapper.VisibilitySourceMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class VisibilityReportService {

    private final VisibilityRunMapper runMapper;
    private final VisibilityResponseMapper responseMapper;
    private final VisibilityCompetitorMentionMapper competitorMentionMapper;
    private final VisibilityApiUsageMapper apiUsageMapper;
    private final VisibilitySourceMapper sourceMapper;
    private final TenantGuard tenantGuard;

    public VisibilityReportService(
            VisibilityRunMapper runMapper,
            VisibilityResponseMapper responseMapper,
            VisibilityCompetitorMentionMapper competitorMentionMapper,
            VisibilityApiUsageMapper apiUsageMapper,
            VisibilitySourceMapper sourceMapper,
            TenantGuard tenantGuard
    ) {
        this.runMapper = runMapper;
        this.responseMapper = responseMapper;
        this.competitorMentionMapper = competitorMentionMapper;
        this.apiUsageMapper = apiUsageMapper;
        this.sourceMapper = sourceMapper;
        this.tenantGuard = tenantGuard;
    }

    public VisibilityRunReportResponse getReport(Long runId) {
        Long tenantId = tenantGuard.requireTenantId();
        return getReportForTenant(runId, tenantId);
    }

    public VisibilityRunReportResponse getReportForTenant(Long runId, Long tenantId) {
        VisibilityRun run = runMapper.selectOne(new LambdaQueryWrapper<VisibilityRun>()
                .eq(VisibilityRun::getId, runId)
                .eq(VisibilityRun::getTenantId, tenantId)
                .eq(VisibilityRun::getDeleted, 0));

        if (run == null) {
            throw new IllegalArgumentException("检测任务不存在");
        }

        List<VisibilityResponse> responses = responseMapper.selectList(
                new LambdaQueryWrapper<VisibilityResponse>()
                        .eq(VisibilityResponse::getTenantId, tenantId)
                        .eq(VisibilityResponse::getRunId, runId)
                        .orderByAsc(VisibilityResponse::getId)
        );

        List<VisibilityCompetitorMention> competitorMentions = competitorMentionMapper.selectList(
                new LambdaQueryWrapper<VisibilityCompetitorMention>()
                        .eq(VisibilityCompetitorMention::getTenantId, tenantId)
                        .eq(VisibilityCompetitorMention::getRunId, runId)
                        .orderByAsc(VisibilityCompetitorMention::getId)
        );

        List<VisibilityApiUsage> apiUsages = apiUsageMapper.selectList(
                new LambdaQueryWrapper<VisibilityApiUsage>()
                        .eq(VisibilityApiUsage::getTenantId, tenantId)
                        .eq(VisibilityApiUsage::getRunId, runId)
                        .orderByAsc(VisibilityApiUsage::getId)
        );

        List<VisibilitySource> sources = sourceMapper.selectList(
                new LambdaQueryWrapper<VisibilitySource>()
                        .eq(VisibilitySource::getTenantId, tenantId)
                        .eq(VisibilitySource::getRunId, runId)
                        .eq(VisibilitySource::getDeleted, 0)
                        .orderByAsc(VisibilitySource::getId)
        );

        return new VisibilityRunReportResponse(
                toOverview(run),
                responses.stream().map(this::toResponseItem).toList(),
                competitorMentions.stream().map(this::toCompetitorMentionItem).toList(),
                apiUsages.stream().map(this::toApiUsageItem).toList(),
                buildCitationAnalysis(responses, sources),
                buildRiskQuestions(responses, competitorMentions),
                buildRecommendations(run, responses, competitorMentions, sources),
                buildRegionBreakdown(responses),
                buildModelBreakdown(responses)
        );
    }

    /** 按地区聚合可见度指标 */
    private List<VisibilityRunReportResponse.BreakdownItem> buildRegionBreakdown(List<VisibilityResponse> responses) {
        Map<String, List<VisibilityResponse>> byRegion = responses.stream()
                .filter(item -> !"success".equals(item.getStatus()) || item.getRegion() != null)
                .collect(Collectors.groupingBy(
                        item -> item.getRegion() == null || item.getRegion().isBlank() ? "unknown" : item.getRegion(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));
        return byRegion.entrySet().stream()
                .map(entry -> toBreakdownItem("region", entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(VisibilityRunReportResponse.BreakdownItem::answerCount).reversed())
                .toList();
    }

    /** 按模型角色（provider）聚合可见度指标 */
    private List<VisibilityRunReportResponse.BreakdownItem> buildModelBreakdown(List<VisibilityResponse> responses) {
        Map<String, List<VisibilityResponse>> byProvider = responses.stream()
                .collect(Collectors.groupingBy(
                        item -> item.getProvider() == null || item.getProvider().isBlank() ? "unknown" : item.getProvider(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));
        return byProvider.entrySet().stream()
                .map(entry -> toBreakdownItem("model", entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(VisibilityRunReportResponse.BreakdownItem::answerCount).reversed())
                .toList();
    }

    private VisibilityRunReportResponse.BreakdownItem toBreakdownItem(
            String dimension,
            String rawKey,
            List<VisibilityResponse> items
    ) {
        int total = items.size();
        long mentioned = items.stream().filter(item -> Boolean.TRUE.equals(item.getBrandMentioned())).count();
        long recommended = items.stream().filter(item -> Boolean.TRUE.equals(item.getRecommended())).count();
        long firstPlace = items.stream().filter(item -> item.getRankPosition() != null && item.getRankPosition() == 1).count();
        BigDecimal totalScore = items.stream()
                .map(VisibilityResponse::getVisibilityScore)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal avgScore = total == 0 ? BigDecimal.ZERO
                : totalScore.divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);

        String label = "model".equals(dimension)
                ? com.lingque.geo.visibility.VisibilityProviderNames.label(rawKey)
                : com.lingque.geo.visibility.VisibilityRegion.label(rawKey);

        return new VisibilityRunReportResponse.BreakdownItem(
                dimension,
                label,
                total,
                (int) mentioned,
                (int) recommended,
                (int) firstPlace,
                percent(mentioned, total),
                percent(recommended, total),
                avgScore
        );
    }

    private VisibilityRunReportResponse.CitationAnalysis buildCitationAnalysis(
            List<VisibilityResponse> responses,
            List<VisibilitySource> sources
    ) {
        int total = sources.size();
        int owned = (int) sources.stream().filter(item -> Boolean.TRUE.equals(item.getIsOwned())).count();
        Set<Long> citedResponses = sources.stream().map(VisibilitySource::getResponseId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());

        Map<String, List<VisibilitySource>> byDomain = sources.stream()
                .filter(item -> item.getDomain() != null && !item.getDomain().isBlank())
                .collect(Collectors.groupingBy(VisibilitySource::getDomain, LinkedHashMap::new, Collectors.toList()));
        List<VisibilityRunReportResponse.SourceDomainItem> domains = byDomain.entrySet().stream()
                .map(entry -> new VisibilityRunReportResponse.SourceDomainItem(
                        entry.getKey(),
                        entry.getValue().size(),
                        (int) entry.getValue().stream().map(VisibilitySource::getResponseId).distinct().count(),
                        entry.getValue().stream().anyMatch(item -> Boolean.TRUE.equals(item.getIsOwned())),
                        percent(entry.getValue().size(), total)
                ))
                .sorted(Comparator.comparing(VisibilityRunReportResponse.SourceDomainItem::citationCount).reversed())
                .toList();

        Map<String, List<VisibilitySource>> byUrl = sources.stream()
                .filter(item -> item.getNormalizedUrl() != null && !item.getNormalizedUrl().isBlank())
                .collect(Collectors.groupingBy(VisibilitySource::getNormalizedUrl, LinkedHashMap::new, Collectors.toList()));
        List<VisibilityRunReportResponse.SourceUrlItem> urls = byUrl.entrySet().stream()
                .map(entry -> new VisibilityRunReportResponse.SourceUrlItem(
                        entry.getKey(), entry.getValue().getFirst().getDomain(), entry.getValue().size(),
                        (int) entry.getValue().stream().map(VisibilitySource::getResponseId).distinct().count(),
                        entry.getValue().stream().anyMatch(item -> Boolean.TRUE.equals(item.getIsOwned()))
                ))
                .sorted(Comparator.comparing(VisibilityRunReportResponse.SourceUrlItem::citationCount).reversed())
                .limit(30)
                .toList();

        Map<Long, VisibilityResponse> responseById = responses.stream()
                .collect(Collectors.toMap(VisibilityResponse::getId, item -> item, (left, right) -> left));
        Map<String, List<VisibilityResponse>> responsesByProvider = responses.stream()
                .collect(Collectors.groupingBy(item -> item.getProvider() == null ? "unknown" : item.getProvider()));
        Map<String, List<VisibilitySource>> sourcesByProvider = new HashMap<>();
        for (VisibilitySource source : sources) {
            VisibilityResponse response = responseById.get(source.getResponseId());
            String provider = response == null || response.getProvider() == null ? "unknown" : response.getProvider();
            sourcesByProvider.computeIfAbsent(provider, ignored -> new ArrayList<>()).add(source);
        }
        List<VisibilityRunReportResponse.PlatformCitationItem> platforms = responsesByProvider.entrySet().stream()
                .map(entry -> {
                    List<VisibilitySource> providerSources = sourcesByProvider.getOrDefault(entry.getKey(), List.of());
                    Set<Long> providerCited = providerSources.stream().map(VisibilitySource::getResponseId).collect(Collectors.toSet());
                    Set<Long> providerOwned = providerSources.stream().filter(item -> Boolean.TRUE.equals(item.getIsOwned()))
                            .map(VisibilitySource::getResponseId).collect(Collectors.toSet());
                    return new VisibilityRunReportResponse.PlatformCitationItem(
                            entry.getKey(), entry.getValue().size(), providerCited.size(), providerOwned.size(),
                            providerSources.size(), percent(providerCited.size(), entry.getValue().size()));
                })
                .sorted(Comparator.comparing(VisibilityRunReportResponse.PlatformCitationItem::citationRate).reversed())
                .toList();

        return new VisibilityRunReportResponse.CitationAnalysis(
                total, byDomain.size(), owned, percent(owned, total), citedResponses.size(),
                percent(citedResponses.size(), responses.size()), domains, urls, platforms);
    }

    private BigDecimal percent(long numerator, long denominator) {
        if (denominator <= 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(numerator).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }

    private VisibilityRunReportResponse.RunOverview toOverview(VisibilityRun run) {
        return new VisibilityRunReportResponse.RunOverview(
                run.getId(),
                run.getName(),
                run.getBrandName(),
                run.getIndustry(),
                run.getRegion(),
                run.getStatus(),
                run.getTotalJobs(),
                run.getCompletedJobs(),
                run.getFailedJobs(),
                run.getBrandMentionRate(),
                run.getRecommendRate(),
                run.getFirstPlaceRate(),
                run.getCompetitorPressureRate(),
                run.getSourceCoverageRate(),
                run.getModelCoverageRate(),
                run.getVisibilityScore(),
                run.getTopCompetitor(),
                run.getCreatedAt(),
                run.getStartedAt(),
                run.getCompletedAt()
        );
    }

    private VisibilityRunReportResponse.ResponseItem toResponseItem(VisibilityResponse response) {
        return new VisibilityRunReportResponse.ResponseItem(
                response.getId(),
                response.getJobId(),
                response.getPromptId(),
                response.getProvider(),
                response.getModel(),
                response.getQuestion(),
                response.getAnswer(),
                response.getBrandMentioned(),
                response.getRecommended(),
                response.getMentionCount(),
                response.getRankPosition(),
                response.getBrandFirstPosition(),
                response.getVisibilityScore(),
                response.getSummary(),
                response.getAnswerLength(),
                response.getDurationMs(),
                response.getStatus(),
                response.getErrorMessage(),
                response.getCreatedAt()
        );
    }

    private VisibilityRunReportResponse.CompetitorMentionItem toCompetitorMentionItem(VisibilityCompetitorMention mention) {
        return new VisibilityRunReportResponse.CompetitorMentionItem(
                mention.getId(),
                mention.getResponseId(),
                mention.getCompetitorName(),
                mention.getMentionCount(),
                mention.getFirstPosition(),
                mention.getBeforeBrand(),
                mention.getCreatedAt()
        );
    }

    private VisibilityRunReportResponse.ApiUsageItem toApiUsageItem(VisibilityApiUsage usage) {
        return new VisibilityRunReportResponse.ApiUsageItem(
                usage.getId(),
                usage.getResponseId(),
                usage.getProvider(),
                usage.getModel(),
                usage.getPromptTokens(),
                usage.getCompletionTokens(),
                usage.getTotalTokens(),
                usage.getEstimatedCost(),
                usage.getCreatedAt()
        );
    }

    private List<VisibilityRunReportResponse.RiskQuestionItem> buildRiskQuestions(
            List<VisibilityResponse> responses,
            List<VisibilityCompetitorMention> competitorMentions
    ) {
        List<VisibilityRunReportResponse.RiskQuestionItem> result = new ArrayList<>();

        for (VisibilityResponse response : responses) {
            boolean hasCompetitorBeforeBrand = competitorMentions.stream()
                    .anyMatch(item -> response.getId().equals(item.getResponseId()) && Boolean.TRUE.equals(item.getBeforeBrand()));

            if (!Boolean.TRUE.equals(response.getBrandMentioned())) {
                result.add(new VisibilityRunReportResponse.RiskQuestionItem(
                        response.getId(),
                        response.getQuestion(),
                        response.getProvider(),
                        response.getModel(),
                        "brand_not_mentioned",
                        hasCompetitorBeforeBrand
                                ? "该问题下品牌未被提及，且竞品早于品牌出现或单独出现。"
                                : "该问题下品牌未被提及，属于品牌可见度缺口。",
                        response.getVisibilityScore()
                ));
                continue;
            }

            if (hasCompetitorBeforeBrand) {
                result.add(new VisibilityRunReportResponse.RiskQuestionItem(
                        response.getId(),
                        response.getQuestion(),
                        response.getProvider(),
                        response.getModel(),
                        "competitor_before_brand",
                        "该问题下品牌已出现，但竞品出现顺位更靠前。",
                        response.getVisibilityScore()
                ));
                continue;
            }

            if (!Boolean.TRUE.equals(response.getRecommended())) {
                BigDecimal score = response.getVisibilityScore() == null ? BigDecimal.ZERO : response.getVisibilityScore();
                if (score.compareTo(BigDecimal.valueOf(60)) < 0) {
                    result.add(new VisibilityRunReportResponse.RiskQuestionItem(
                            response.getId(),
                            response.getQuestion(),
                            response.getProvider(),
                            response.getModel(),
                            "low_recommendation",
                            "该问题下品牌虽可能出现，但推荐倾向不足，需要补充更明确的案例、优势和服务内容。",
                            response.getVisibilityScore()
                    ));
                }
            }
        }

        return result;
    }

    private List<VisibilityRunReportResponse.RecommendationItem> buildRecommendations(
            VisibilityRun run,
            List<VisibilityResponse> responses,
            List<VisibilityCompetitorMention> competitorMentions,
            List<VisibilitySource> sources
    ) {
        List<VisibilityRunReportResponse.RecommendationItem> result = new ArrayList<>();

        if (responses.isEmpty()) {
            result.add(new VisibilityRunReportResponse.RecommendationItem(
                    "no_response",
                    "high",
                    "本次检测没有成功回答",
                    "本次检测未产生有效 AI 回答，请优先检查模型配置、API Key、网络连通性和任务执行日志。"
            ));
            return result;
        }

        long notMentioned = responses.stream()
                .filter(item -> !Boolean.TRUE.equals(item.getBrandMentioned()))
                .count();

        long notRecommended = responses.stream()
                .filter(item -> Boolean.TRUE.equals(item.getBrandMentioned()) && !Boolean.TRUE.equals(item.getRecommended()))
                .count();

        long competitorBefore = competitorMentions.stream()
                .filter(item -> Boolean.TRUE.equals(item.getBeforeBrand()))
                .count();

        long ownedCitations = sources.stream().filter(item -> Boolean.TRUE.equals(item.getIsOwned())).count();
        if (ownedCitations == 0) {
            result.add(new VisibilityRunReportResponse.RecommendationItem(
                    "citation_gap",
                    "high",
                    "补齐自有域名引用缺口",
                    "本次 AI 回答没有引用品牌自有域名。建议围绕高频问题建设可独立引用的统计、FAQ、对比页和权威说明，并优先分析报告中的高频第三方来源。"
            ));
        }

        if (notMentioned > 0) {
            result.add(new VisibilityRunReportResponse.RecommendationItem(
                    "brand_not_mentioned",
                    "high",
                    "优先补齐品牌不可见问题",
                    "本次检测中有 " + notMentioned + " 个问题没有提及品牌。建议围绕这些问题补充官网内容、案例页、问答页和行业解释型内容，提高模型可引用的信息密度。"
            ));
        }

        if (competitorBefore > 0) {
            result.add(new VisibilityRunReportResponse.RecommendationItem(
                    "competitor_pressure",
                    "high",
                    "处理竞品压制场景",
                    "本次检测中存在竞品早于品牌出现的情况。建议分析竞品被提及的关键词和场景，补充对比型内容、服务能力说明和第三方背书内容。"
            ));
        }

        if (notRecommended > 0) {
            result.add(new VisibilityRunReportResponse.RecommendationItem(
                    "low_recommend_rate",
                    "medium",
                    "提升推荐倾向",
                    "部分回答虽然提及品牌，但没有形成明确推荐。建议补充客户案例、服务流程、适用场景、价格说明和差异化优势，让 AI 更容易给出推荐性表述。"
            ));
        }

        BigDecimal visibilityScore = run.getVisibilityScore() == null ? BigDecimal.ZERO : run.getVisibilityScore();
        if (visibilityScore.compareTo(BigDecimal.valueOf(60)) < 0) {
            result.add(new VisibilityRunReportResponse.RecommendationItem(
                    "low_visibility_score",
                    "high",
                    "整体可见度分数偏低",
                    "当前 AI 可见度总分低于 60，说明品牌在核心问题下尚未形成稳定曝光。建议优先建设核心关键词内容集，并持续进行回测。"
            ));
        }

        if (result.isEmpty()) {
            result.add(new VisibilityRunReportResponse.RecommendationItem(
                    "stable_visibility",
                    "low",
                    "本次可见度表现较稳定",
                    "本次检测未发现明显高风险问题。建议保持内容更新，并扩大检测问题和模型范围，持续监控趋势变化。"
            ));
        }

        return result;
    }
}
