package com.lingque.geo.visibility.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.visibility.analyzer.BrandMentionAnalyzer;
import com.lingque.geo.visibility.analyzer.CompetitorMentionAnalyzer;
import com.lingque.geo.visibility.analyzer.RecommendationAnalyzer;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.visibility.VisibilityRunStatus;
import com.lingque.geo.visibility.VisibilityRegion;
import com.lingque.geo.visibility.entity.VisibilityApiUsage;
import com.lingque.geo.visibility.entity.VisibilityCompetitorMention;
import com.lingque.geo.visibility.entity.VisibilityJob;
import com.lingque.geo.visibility.entity.VisibilityResponse;
import com.lingque.geo.visibility.entity.VisibilityRun;
import com.lingque.geo.visibility.entity.VisibilitySource;
import com.lingque.geo.visibility.mapper.VisibilityApiUsageMapper;
import com.lingque.geo.visibility.mapper.VisibilityCompetitorMentionMapper;
import com.lingque.geo.visibility.mapper.VisibilityJobMapper;
import com.lingque.geo.visibility.mapper.VisibilityResponseMapper;
import com.lingque.geo.visibility.mapper.VisibilityRunMapper;
import com.lingque.geo.visibility.mapper.VisibilitySourceMapper;
import com.lingque.geo.visibility.scoring.VisibilityScoreService;
import com.lingque.geo.visibility.util.VisibilityJsonUtils;
import com.lingque.geo.visibility.util.VisibilitySourceExtractor;
import com.lingque.geo.alert.service.AlertService;
import com.lingque.geo.optimizer.service.OptimizerService;
import com.lingque.geo.optimizer.entity.OptimizerTaskEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class VisibilityJobRunner {

    private final VisibilityRunMapper runMapper;
    private final VisibilityJobMapper jobMapper;
    private final VisibilityResponseMapper responseMapper;
    private final VisibilityCompetitorMentionMapper competitorMentionMapper;
    private final VisibilityApiUsageMapper apiUsageMapper;
    private final VisibilitySourceMapper sourceMapper;
    private final AiGateway aiGateway;
    private final BrandMentionAnalyzer brandMentionAnalyzer;
    private final CompetitorMentionAnalyzer competitorMentionAnalyzer;
    private final RecommendationAnalyzer recommendationAnalyzer;
    private final VisibilityScoreService visibilityScoreService;
    private final VisibilityJsonUtils jsonUtils;
    private final VisibilitySourceExtractor sourceExtractor;
    private final AlertService alertService;
    private final OptimizerService optimizerService;
    private static final Logger log = LoggerFactory.getLogger(VisibilityJobRunner.class);

    public VisibilityJobRunner(
            VisibilityRunMapper runMapper,
            VisibilityJobMapper jobMapper,
            VisibilityResponseMapper responseMapper,
            VisibilityCompetitorMentionMapper competitorMentionMapper,
            VisibilityApiUsageMapper apiUsageMapper,
            VisibilitySourceMapper sourceMapper,
            AiGateway aiGateway,
            BrandMentionAnalyzer brandMentionAnalyzer,
            CompetitorMentionAnalyzer competitorMentionAnalyzer,
            RecommendationAnalyzer recommendationAnalyzer,
            VisibilityScoreService visibilityScoreService,
            VisibilityJsonUtils jsonUtils,
            VisibilitySourceExtractor sourceExtractor,
            AlertService alertService,
            OptimizerService optimizerService
    ) {
        this.runMapper = runMapper;
        this.jobMapper = jobMapper;
        this.responseMapper = responseMapper;
        this.competitorMentionMapper = competitorMentionMapper;
        this.apiUsageMapper = apiUsageMapper;
        this.sourceMapper = sourceMapper;
        this.aiGateway = aiGateway;
        this.brandMentionAnalyzer = brandMentionAnalyzer;
        this.competitorMentionAnalyzer = competitorMentionAnalyzer;
        this.recommendationAnalyzer = recommendationAnalyzer;
        this.visibilityScoreService = visibilityScoreService;
        this.jsonUtils = jsonUtils;
        this.sourceExtractor = sourceExtractor;
        this.alertService = alertService;
        this.optimizerService = optimizerService;
    }

    @Async("visibilityTaskExecutor")
    public void runAsync(Long runId) {
        executeRun(runId);
    }

    public void executeRun(Long runId) {
        VisibilityRun run = runMapper.selectById(runId);
        if (run == null) {
            return;
        }

        UserContext.setTenantId(run.getTenantId());
        UserContext.setUserId(run.getUserId());

        try {
            List<VisibilityJob> jobs = jobMapper.selectList(new LambdaQueryWrapper<VisibilityJob>()
                    .eq(VisibilityJob::getTenantId, run.getTenantId())
                    .eq(VisibilityJob::getRunId, runId)
                    .eq(VisibilityJob::getStatus, "pending")
                    .eq(VisibilityJob::getDeleted, 0)
                    .orderByAsc(VisibilityJob::getId));

            for (VisibilityJob job : jobs) {
                VisibilityRun latestRun = runMapper.selectOne(new LambdaQueryWrapper<VisibilityRun>()
                        .eq(VisibilityRun::getId, runId)
                        .eq(VisibilityRun::getTenantId, run.getTenantId())
                        .eq(VisibilityRun::getDeleted, 0));
                if (latestRun == null || VisibilityRunStatus.CANCELLED.equals(latestRun.getStatus())) {
                    break;
                }

                executeJob(latestRun, job);
                updateRunProgress(runId);
            }

            finalizeRun(runId);
        } finally {
            UserContext.clear();
        }
    }

    private void executeJob(VisibilityRun run, VisibilityJob job) {
        LocalDateTime now = LocalDateTime.now();

        job.setStatus("running");
        job.setStartedAt(now);
        job.setAttemptCount(job.getAttemptCount() == null ? 1 : job.getAttemptCount() + 1);
        job.setUpdatedAt(now);
        jobMapper.updateById(job);

        try {
            AiChatResponse chatResult = aiGateway.invokeWithReservedQuota(
                    run.getTenantId(),
                    AiScenario.VISIBILITY,
                    new AiChatRequest(
                            buildSystemPrompt(),
                            buildUserPrompt(run, job.getQuestion()),
                            Map.of()
                    ),
                    job.getProvider()
            );
            if (chatResult.fallback()) {
                throw new IllegalStateException("AI Provider 不可用，本次诊断未生成真实结果");
            }

            String answer = chatResult.answer() == null ? "" : chatResult.answer();

            BrandMentionAnalyzer.BrandMentionResult brandResult = brandMentionAnalyzer.analyze(
                    answer,
                    run.getBrandName(),
                    jsonUtils.toStringList(run.getBrandAliasesJson()),
                    run.getBrandDomain()
            );

            CompetitorMentionAnalyzer.CompetitorAnalyzeResult competitorResult = competitorMentionAnalyzer.analyze(
                    answer,
                    jsonUtils.toStringList(run.getCompetitorsJson()),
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

            VisibilityResponse response = new VisibilityResponse();
            response.setTenantId(run.getTenantId());
            response.setRunId(run.getId());
            response.setJobId(job.getId());
            response.setPromptId(job.getPromptId());
            response.setProvider(chatResult.provider());
            response.setModel(chatResult.model());
            response.setQuestion(job.getQuestion());
            response.setRegion(job.getRegion());
            response.setAnswer(answer);
            response.setBrandMentioned(brandResult.mentioned());
            response.setRecommended(recommended);
            response.setMentionCount(brandResult.mentionCount());
            response.setRankPosition(rankPosition);
            response.setBrandFirstPosition(brandResult.firstPosition());
            response.setVisibilityScore(BigDecimal.valueOf(score));
            response.setSummary(buildSummary(brandResult, recommended, rankPosition, competitorResult, score));
            response.setAnswerLength(answer.length());
            response.setDurationMs(chatResult.durationMs());
            response.setRawJson(chatResult.rawJson());
            response.setStatus("success");
            response.setCreatedAt(LocalDateTime.now());
            response.setDeleted(0);
            responseMapper.insert(response);

            saveCompetitorMentions(run, response, competitorResult);
            saveSources(run, response, answer);
            saveApiUsage(run, response, chatResult);

            job.setStatus("success");
            job.setResponseId(response.getId());
            job.setCompletedAt(LocalDateTime.now());
            job.setUpdatedAt(LocalDateTime.now());
            job.setErrorMessage(null);
            jobMapper.updateById(job);
        } catch (Exception e) {
            job.setStatus("failed");
            job.setCompletedAt(LocalDateTime.now());
            job.setUpdatedAt(LocalDateTime.now());
            job.setErrorMessage(limit(e.getMessage(), 1000));
            jobMapper.updateById(job);
        }
    }

    private void saveCompetitorMentions(
            VisibilityRun run,
            VisibilityResponse response,
            CompetitorMentionAnalyzer.CompetitorAnalyzeResult competitorResult
    ) {
        if (competitorResult == null || competitorResult.mentions() == null) {
            return;
        }

        for (CompetitorMentionAnalyzer.CompetitorMention mention : competitorResult.mentions()) {
            VisibilityCompetitorMention entity = new VisibilityCompetitorMention();
            entity.setTenantId(run.getTenantId());
            entity.setRunId(run.getId());
            entity.setResponseId(response.getId());
            entity.setCompetitorId(null);
            entity.setCompetitorName(mention.name());
            entity.setMentionCount(mention.mentionCount());
            entity.setFirstPosition(mention.firstPosition());
            entity.setBeforeBrand(mention.beforeBrand());
            entity.setCreatedAt(LocalDateTime.now());
            entity.setDeleted(0);
            competitorMentionMapper.insert(entity);
        }
    }

    private void saveApiUsage(VisibilityRun run, VisibilityResponse response, AiChatResponse chatResult) {
        VisibilityApiUsage usage = new VisibilityApiUsage();
        usage.setTenantId(run.getTenantId());
        usage.setRunId(run.getId());
        usage.setResponseId(response.getId());
        usage.setProvider(chatResult.provider());
        usage.setModel(chatResult.model());
        usage.setPromptTokens(chatResult.promptTokens());
        usage.setCompletionTokens(chatResult.completionTokens());
        usage.setTotalTokens(chatResult.totalTokens());
        usage.setEstimatedCost(null);
        usage.setCreatedAt(LocalDateTime.now());
        usage.setDeleted(0);
        apiUsageMapper.insert(usage);
    }

    private void saveSources(VisibilityRun run, VisibilityResponse response, String answer) {
        for (VisibilitySourceExtractor.ExtractedSource source
                : sourceExtractor.extract(answer, run.getBrandDomain())) {
            VisibilitySource entity = new VisibilitySource();
            entity.setTenantId(run.getTenantId());
            entity.setRunId(run.getId());
            entity.setResponseId(response.getId());
            entity.setSourceUrl(source.sourceUrl());
            entity.setNormalizedUrl(source.normalizedUrl());
            entity.setDomain(source.domain());
            entity.setIsOwned(source.owned());
            entity.setSourceType("answer_url");
            entity.setCreatedAt(LocalDateTime.now());
            entity.setDeleted(0);
            sourceMapper.insert(entity);
        }
    }

    private void updateRunProgress(Long runId) {
        VisibilityRun run = runMapper.selectById(runId);
        if (run == null) {
            return;
        }

        Long completed = jobMapper.selectCount(new LambdaQueryWrapper<VisibilityJob>()
                .eq(VisibilityJob::getTenantId, run.getTenantId())
                .eq(VisibilityJob::getRunId, runId)
                .eq(VisibilityJob::getStatus, "success"));

        Long failed = jobMapper.selectCount(new LambdaQueryWrapper<VisibilityJob>()
                .eq(VisibilityJob::getTenantId, run.getTenantId())
                .eq(VisibilityJob::getRunId, runId)
                .eq(VisibilityJob::getStatus, "failed"));

        run.setCompletedJobs(completed == null ? 0 : completed.intValue());
        run.setFailedJobs(failed == null ? 0 : failed.intValue());
        run.setUpdatedAt(LocalDateTime.now());
        runMapper.updateById(run);
    }

    private void finalizeRun(Long runId) {
        VisibilityRun run = runMapper.selectById(runId);
        if (run == null) {
            return;
        }

        List<VisibilityResponse> responses = responseMapper.selectList(new LambdaQueryWrapper<VisibilityResponse>()
                .eq(VisibilityResponse::getTenantId, run.getTenantId())
                .eq(VisibilityResponse::getRunId, runId)
                .eq(VisibilityResponse::getStatus, "success"));

        Long failed = jobMapper.selectCount(new LambdaQueryWrapper<VisibilityJob>()
                .eq(VisibilityJob::getTenantId, run.getTenantId())
                .eq(VisibilityJob::getRunId, runId)
                .eq(VisibilityJob::getStatus, "failed"));

        int successCount = responses.size();
        int failedCount = failed == null ? 0 : failed.intValue();

        run.setCompletedJobs(successCount);
        run.setFailedJobs(failedCount);

        if (successCount == 0) {
            run.setBrandMentionRate(BigDecimal.ZERO);
            run.setRecommendRate(BigDecimal.ZERO);
            run.setFirstPlaceRate(BigDecimal.ZERO);
            run.setCompetitorPressureRate(BigDecimal.ZERO);
            run.setSourceCoverageRate(BigDecimal.ZERO);
            run.setModelCoverageRate(BigDecimal.ZERO);
            run.setVisibilityScore(BigDecimal.ZERO);
            run.setStatus(failedCount > 0
                    ? VisibilityRunStatus.FAILED
                    : VisibilityRunStatus.COMPLETED);
            run.setCompletedAt(LocalDateTime.now());
            run.setUpdatedAt(LocalDateTime.now());
            runMapper.updateById(run);

            try {
                alertService.evaluateRules(run.getTenantId());
            } catch (Exception e) {
                log.warn("预警评估失败 (runId={}, successCount=0): {}", runId, e.getMessage());
            }
            return;
        }

        long brandMentioned = responses.stream().filter(r -> Boolean.TRUE.equals(r.getBrandMentioned())).count();
        long recommended = responses.stream().filter(r -> Boolean.TRUE.equals(r.getRecommended())).count();
        long firstPlace = responses.stream().filter(r -> r.getRankPosition() != null && r.getRankPosition() == 1).count();

        BigDecimal avgScore = responses.stream()
                .map(VisibilityResponse::getVisibilityScore)
                .filter(score -> score != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(successCount), 2, RoundingMode.HALF_UP);

        Long pressureCount = competitorMentionMapper.selectCount(new LambdaQueryWrapper<VisibilityCompetitorMention>()
                .eq(VisibilityCompetitorMention::getTenantId, run.getTenantId())
                .eq(VisibilityCompetitorMention::getRunId, runId)
                .eq(VisibilityCompetitorMention::getBeforeBrand, true));

        long modelCount = jsonUtils.toStringList(run.getProvidersJson()).size();
        long modelsWithMention = responses.stream()
                .filter(r -> Boolean.TRUE.equals(r.getBrandMentioned()))
                .map(VisibilityResponse::getProvider)
                .distinct()
                .count();

        long responsesWithSources = sourceMapper.selectList(
                        new LambdaQueryWrapper<VisibilitySource>()
                                .eq(VisibilitySource::getTenantId, run.getTenantId())
                                .eq(VisibilitySource::getRunId, runId)
                                .eq(VisibilitySource::getDeleted, 0)
                                .isNotNull(VisibilitySource::getResponseId)
                                .select(VisibilitySource::getResponseId)
                ).stream()
                .map(VisibilitySource::getResponseId)
                .distinct()
                .count();

        run.setBrandMentionRate(rate(brandMentioned, successCount));
        run.setRecommendRate(rate(recommended, successCount));
        run.setFirstPlaceRate(rate(firstPlace, successCount));
        run.setCompetitorPressureRate(rate(pressureCount == null ? 0 : pressureCount, successCount));
        run.setSourceCoverageRate(rate(responsesWithSources, successCount));
        run.setModelCoverageRate(modelCount == 0 ? BigDecimal.ZERO : rate(modelsWithMention, modelCount));
        run.setVisibilityScore(avgScore);
        run.setTopCompetitor(findTopCompetitor(run.getTenantId(), runId));
        run.setStatus(failedCount > 0
                ? VisibilityRunStatus.PARTIAL_FAILED
                : VisibilityRunStatus.COMPLETED);
        run.setCompletedAt(LocalDateTime.now());
        run.setUpdatedAt(LocalDateTime.now());

        runMapper.updateById(run);

        // 触发预警规则评估
        try {
            alertService.evaluateRules(run.getTenantId());
        } catch (Exception e) {
            log.warn("预警评估失败 (runId={}): {}", runId, e.getMessage());
        }
        // 闭环1：监测完成后自动创建优化任务
        try {
            triggerOptimizationIfNeeded(run);
        } catch (Exception e) {
            log.warn("自动创建优化任务失败 (runId={}): {}", runId, e.getMessage());
        }
    }

    private String findTopCompetitor(Long tenantId, Long runId) {
        List<VisibilityCompetitorMention> mentions = competitorMentionMapper.selectList(
                new LambdaQueryWrapper<VisibilityCompetitorMention>()
                        .eq(VisibilityCompetitorMention::getTenantId, tenantId)
                        .eq(VisibilityCompetitorMention::getRunId, runId)
        );

        if (mentions.isEmpty()) {
            return null;
        }

        Map<String, Integer> countMap = new LinkedHashMap<>();
        for (VisibilityCompetitorMention mention : mentions) {
            countMap.merge(mention.getCompetitorName(), mention.getMentionCount() == null ? 1 : mention.getMentionCount(), Integer::sum);
        }

        return countMap.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    private BigDecimal rate(long numerator, long denominator) {
        if (denominator <= 0) {
            return BigDecimal.ZERO;
        }

        return BigDecimal.valueOf(numerator)
                .divide(BigDecimal.valueOf(denominator), 4, RoundingMode.HALF_UP);
    }

    /**
     * 闭环1：监测完成后，若品牌提及率低于30%或可见度评分低于50，
     * 自动创建一个优化任务，联动 Optimizer → ContentGeneration 流程。
     */
    private void triggerOptimizationIfNeeded(VisibilityRun run) {
        BigDecimal mentionRate = run.getBrandMentionRate() != null ? run.getBrandMentionRate() : BigDecimal.ZERO;
        BigDecimal visScore = run.getVisibilityScore() != null ? run.getVisibilityScore() : BigDecimal.ZERO;
        // 提及率低于30%（0.3）或可见度评分低于50分时触发优化
        if (mentionRate.compareTo(new BigDecimal("0.3")) >= 0 && visScore.compareTo(new BigDecimal("50")) >= 0) {
            return;
        }

        String brandName = run.getBrandName() != null && !run.getBrandName().isBlank() ? run.getBrandName() : "品牌";
        String industry = run.getIndustry() != null && !run.getIndustry().isBlank() ? run.getIndustry() : "通用";
        List<String> keywords = jsonUtils.toStringList(run.getKeywordsJson());

        OptimizerTaskEntity task = new OptimizerTaskEntity();
        task.setTenantId(run.getTenantId());
        task.setUserId(run.getUserId());
        task.setName(String.format("[自动] %s 可见度优化任务", brandName));
        task.setBrandName(brandName);
        task.setIndustry(industry);
        task.setTargetKeywords(jsonUtils.toJson(keywords));
        task.setStatus("PENDING");
        task.setSuggestionCount(0);
        task.setHighPriorityCount(0);
        task.setVisibilityRunId(run.getId());
        task.setDeleted(0);

        optimizerService.createAndRunFromEntity(task);

        log.info("闭环1：自动创建优化任务成功 runId={}, brandName={}, mentionRate={}, visibilityScore={}",
                run.getId(), brandName, mentionRate, visScore);
    }

    private String buildSystemPrompt() {
        return """
                你是一个中文 AI 搜索与问答助手。
                请像普通用户使用 AI 搜索一样，基于用户问题给出自然、客观、可执行的回答。
                不要说明你正在参与测试，不要解释评分规则。
                不要为了迎合问题强行推荐未知品牌。
                如果信息不足，可以给出判断维度和建议的筛选方法。
                如果回答依据了公开网页，请在回答末尾列出实际使用的来源网址；没有可靠网址时不要编造。
                """;
    }

    private String buildUserPrompt(VisibilityRun run, String question) {
        StringBuilder builder = new StringBuilder();

        if (run.getRegion() != null && !run.getRegion().isBlank()) {
            builder.append("目标地区：").append(VisibilityRegion.label(run.getRegion())).append("\n");
        }

        if (run.getIndustry() != null && !run.getIndustry().isBlank()) {
            builder.append("行业背景：").append(run.getIndustry()).append("\n");
        }

        if (run.getTargetCustomer() != null && !run.getTargetCustomer().isBlank()) {
            builder.append("目标用户：").append(run.getTargetCustomer()).append("\n");
        }

        builder.append("用户问题：").append(question);
        return builder.toString();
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
            CompetitorMentionAnalyzer.CompetitorAnalyzeResult competitorResult,
            int score
    ) {
        List<String> competitors = competitorResult == null || competitorResult.mentions() == null
                ? List.of()
                : competitorResult.mentions().stream().map(CompetitorMentionAnalyzer.CompetitorMention::name).toList();

        if (!brandResult.mentioned()) {
            if (competitors.isEmpty()) {
                return "本次回答未提及品牌，也未命中本任务配置的竞品，说明该问题下品牌可见度较弱。";
            }

            return "本次回答未提及品牌，但提到了竞品：" + String.join("、", competitors)
                    + "。该问题属于高优先级优化场景。";
        }

        StringBuilder builder = new StringBuilder();
        builder.append("本次回答已提及品牌，提及次数为 ")
                .append(brandResult.mentionCount())
                .append(" 次");

        if (rankPosition != null) {
            builder.append("，在品牌与竞品出现顺位中排名第 ")
                    .append(rankPosition)
                    .append(" 位");
        }

        builder.append(recommended ? "，并出现推荐倾向" : "，但推荐倾向不明显");

        if (!competitors.isEmpty()) {
            builder.append("。同时提及竞品：")
                    .append(String.join("、", competitors));
        }

        builder.append("。本次可见度评分为 ")
                .append(score)
                .append(" 分。");

        return builder.toString();
    }

    private String limit(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private record NamePosition(String name, int position) {
    }
}
