package com.lingque.geo.visibility.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.visibility.VisibilityRunStatus;
import com.lingque.geo.visibility.dto.VisibilityKeywordRankingResponse;
import com.lingque.geo.visibility.entity.VisibilityResponse;
import com.lingque.geo.visibility.entity.VisibilityRun;
import com.lingque.geo.visibility.mapper.VisibilityResponseMapper;
import com.lingque.geo.visibility.mapper.VisibilityRunMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 关键词（问题）维度排名追踪。
 *
 * <p>按 AI 提问聚合历史批次回答，输出每个关键词最新一批次的品牌提及率、推荐率与平均顺位，
 * 并对比上一批次给出变化方向，帮助识别 AI 搜索中的可见度缺口。
 */
@Service
public class VisibilityKeywordRankingService {

    private final VisibilityRunMapper runMapper;
    private final VisibilityResponseMapper responseMapper;
    private final TenantGuard tenantGuard;

    public VisibilityKeywordRankingService(VisibilityRunMapper runMapper,
                                           VisibilityResponseMapper responseMapper,
                                           TenantGuard tenantGuard) {
        this.runMapper = runMapper;
        this.responseMapper = responseMapper;
        this.tenantGuard = tenantGuard;
    }

    public VisibilityKeywordRankingResponse getKeywordRanking(int limit) {
        Long tenantId = tenantGuard.requireTenantId();
        int safeLimit = Math.max(2, Math.min(limit, 50));

        List<VisibilityRun> runs = runMapper.selectList(new LambdaQueryWrapper<VisibilityRun>()
                .eq(VisibilityRun::getTenantId, tenantId)
                .in(VisibilityRun::getStatus, VisibilityRunStatus.reportableStatuses())
                .eq(VisibilityRun::getDeleted, 0)
                .orderByDesc(VisibilityRun::getCompletedAt)
                .last("LIMIT " + safeLimit));
        if (runs.isEmpty()) {
            return new VisibilityKeywordRankingResponse(List.of());
        }
        Collections.reverse(runs);

        List<Long> runIds = runs.stream().map(VisibilityRun::getId).toList();
        List<VisibilityResponse> responses = responseMapper.selectList(new LambdaQueryWrapper<VisibilityResponse>()
                .eq(VisibilityResponse::getTenantId, tenantId)
                .in(VisibilityResponse::getRunId, runIds));

        // 按 run 分组，便于逐批次统计
        Map<Long, List<VisibilityResponse>> responsesByRun = new HashMap<>();
        responses.forEach(item -> responsesByRun.computeIfAbsent(item.getRunId(), ignored -> new ArrayList<>()).add(item));

        // 每个关键词：按批次顺序收集统计结果
        Map<String, List<QuestionBatch>> byQuestion = new LinkedHashMap<>();
        for (VisibilityRun run : runs) {
            List<VisibilityResponse> runResponses = responsesByRun.getOrDefault(run.getId(), List.of());
            for (VisibilityResponse response : runResponses) {
                String question = response.getQuestion();
                if (!StringUtils.hasText(question)) {
                    continue;
                }
                question = question.trim();
                byQuestion.computeIfAbsent(question, ignored -> new ArrayList<>())
                        .add(new QuestionBatch(run.getId(), run.getName(), run.getCompletedAt(), response));
            }
        }

        List<VisibilityKeywordRankingResponse.KeywordRankingItem> items = byQuestion.entrySet().stream()
                .map(entry -> buildItem(entry.getKey(), entry.getValue()))
                .sorted(Comparator
                        .comparing(VisibilityKeywordRankingResponse.KeywordRankingItem::mentionRate)
                        .thenComparing(VisibilityKeywordRankingResponse.KeywordRankingItem::recommendRate))
                .toList();

        return new VisibilityKeywordRankingResponse(items);
    }

    private VisibilityKeywordRankingResponse.KeywordRankingItem buildItem(String question,
                                                                          List<QuestionBatch> batches) {
        QuestionBatch latest = batches.getLast();
        QuestionBatch previous = batches.size() > 1 ? batches.get(batches.size() - 2) : null;

        int answered = latest.stats.answers;
        int mentioned = latest.stats.mentions;
        BigDecimal mentionRate = percent(mentioned, answered);
        BigDecimal recommendRate = percent(latest.stats.recommends, answered);
        BigDecimal avgRank = latest.stats.totalRank == null || latest.stats.rankCount == 0
                ? null
                : latest.stats.totalRank.divide(BigDecimal.valueOf(latest.stats.rankCount), 2, RoundingMode.HALF_UP);
        BigDecimal score = latest.stats.totalScore == null || latest.stats.scoreCount == 0
                ? null
                : latest.stats.totalScore.divide(BigDecimal.valueOf(latest.stats.scoreCount), 2, RoundingMode.HALF_UP);

        String deltaDirection = "new";
        BigDecimal delta = null;
        if (previous != null) {
            BigDecimal previousRate = percent(previous.stats.mentions, previous.stats.answers);
            delta = mentionRate.subtract(previousRate).setScale(2, RoundingMode.HALF_UP);
            int cmp = delta.compareTo(BigDecimal.ZERO);
            deltaDirection = cmp > 0 ? "up" : (cmp < 0 ? "down" : "flat");
        }

        return new VisibilityKeywordRankingResponse.KeywordRankingItem(
                question,
                latest.runName,
                latest.completedAt == null ? null : latest.completedAt.toString(),
                answered,
                mentioned,
                mentionRate,
                recommendRate,
                avgRank,
                score,
                deltaDirection,
                delta
        );
    }

    private BigDecimal percent(long numerator, long denominator) {
        if (denominator <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(numerator).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }

    /** 单个关键词在某次批次中的聚合统计 */
    private record QuestionBatch(Long runId, String runName, LocalDateTime completedAt, Stats stats) {

        private QuestionBatch(Long runId, String runName, LocalDateTime completedAt, VisibilityResponse response) {
            this(runId, runName, completedAt, new Stats(response));
        }
    }

    /** 增量统计器 */
    private static final class Stats {
        int answers;
        int mentions;
        int recommends;
        int rankCount;
        BigDecimal totalRank = BigDecimal.ZERO;
        int scoreCount;
        BigDecimal totalScore = BigDecimal.ZERO;

        Stats(VisibilityResponse response) {
            add(response);
        }

        void add(VisibilityResponse response) {
            answers++;
            if (Boolean.TRUE.equals(response.getBrandMentioned())) {
                mentions++;
            }
            if (Boolean.TRUE.equals(response.getRecommended())) {
                recommends++;
            }
            if (response.getRankPosition() != null) {
                rankCount++;
                totalRank = totalRank.add(BigDecimal.valueOf(response.getRankPosition()));
            }
            if (response.getVisibilityScore() != null) {
                scoreCount++;
                totalScore = totalScore.add(response.getVisibilityScore());
            }
        }
    }
}
