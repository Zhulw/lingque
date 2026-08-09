package com.lingque.geo.visibility.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.visibility.VisibilityRunStatus;
import com.lingque.geo.visibility.dto.VisibilityTrendResponse;
import com.lingque.geo.visibility.entity.VisibilityResponse;
import com.lingque.geo.visibility.entity.VisibilityRun;
import com.lingque.geo.visibility.entity.VisibilitySource;
import com.lingque.geo.visibility.mapper.VisibilityResponseMapper;
import com.lingque.geo.visibility.mapper.VisibilityRunMapper;
import com.lingque.geo.visibility.mapper.VisibilitySourceMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class VisibilityTrendService {
    private final VisibilityRunMapper runMapper;
    private final VisibilityResponseMapper responseMapper;
    private final VisibilitySourceMapper sourceMapper;
    private final TenantGuard tenantGuard;

    public VisibilityTrendService(VisibilityRunMapper runMapper,
                                  VisibilityResponseMapper responseMapper,
                                  VisibilitySourceMapper sourceMapper,
                                  TenantGuard tenantGuard) {
        this.runMapper = runMapper;
        this.responseMapper = responseMapper;
        this.sourceMapper = sourceMapper;
        this.tenantGuard = tenantGuard;
    }

    public VisibilityTrendResponse getTrend(int limit) {
        Long tenantId = tenantGuard.requireTenantId();
        int safeLimit = Math.max(2, Math.min(limit, 30));
        List<VisibilityRun> runs = runMapper.selectList(new LambdaQueryWrapper<VisibilityRun>()
                .eq(VisibilityRun::getTenantId, tenantId)
                .in(VisibilityRun::getStatus, VisibilityRunStatus.reportableStatuses())
                .eq(VisibilityRun::getDeleted, 0)
                .orderByDesc(VisibilityRun::getCompletedAt)
                .last("LIMIT " + safeLimit));
        Collections.reverse(runs);
        if (runs.isEmpty()) return new VisibilityTrendResponse(List.of(), null, null, 0);

        List<Long> runIds = runs.stream().map(VisibilityRun::getId).toList();
        List<VisibilityResponse> responses = responseMapper.selectList(new LambdaQueryWrapper<VisibilityResponse>()
                .eq(VisibilityResponse::getTenantId, tenantId).in(VisibilityResponse::getRunId, runIds));
        List<VisibilitySource> sources = sourceMapper.selectList(new LambdaQueryWrapper<VisibilitySource>()
                .eq(VisibilitySource::getTenantId, tenantId).in(VisibilitySource::getRunId, runIds)
                .eq(VisibilitySource::getDeleted, 0));

        Map<Long, Integer> answerCount = new HashMap<>();
        responses.forEach(item -> answerCount.merge(item.getRunId(), 1, Integer::sum));
        Map<Long, List<VisibilitySource>> sourcesByRun = new HashMap<>();
        sources.forEach(item -> sourcesByRun.computeIfAbsent(item.getRunId(), ignored -> new ArrayList<>()).add(item));

        List<VisibilityTrendResponse.TrendPoint> points = runs.stream().map(run -> {
            List<VisibilitySource> runSources = sourcesByRun.getOrDefault(run.getId(), List.of());
            int owned = (int) runSources.stream().filter(item -> Boolean.TRUE.equals(item.getIsOwned())).count();
            Set<Long> citedAnswers = new HashSet<>();
            Set<String> domains = new HashSet<>();
            for (VisibilitySource source : runSources) {
                if (source.getResponseId() != null) citedAnswers.add(source.getResponseId());
                if (source.getDomain() != null && !source.getDomain().isBlank()) domains.add(source.getDomain());
            }
            return new VisibilityTrendResponse.TrendPoint(
                    run.getId(), run.getName(), run.getCompletedAt(), run.getVisibilityScore(),
                    runSources.size(), owned, percent(owned, runSources.size()),
                    percent(citedAnswers.size(), answerCount.getOrDefault(run.getId(), 0)), domains.size());
        }).toList();

        if (points.size() < 2) return new VisibilityTrendResponse(points, null, null, 0);
        VisibilityTrendResponse.TrendPoint latest = points.getLast();
        VisibilityTrendResponse.TrendPoint previous = points.get(points.size() - 2);
        return new VisibilityTrendResponse(
                points,
                subtract(latest.visibilityScore(), previous.visibilityScore()),
                subtract(latest.ownedCitationShare(), previous.ownedCitationShare()),
                latest.uniqueDomains() - previous.uniqueDomains());
    }

    private BigDecimal percent(long numerator, long denominator) {
        if (denominator <= 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(numerator).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal subtract(BigDecimal left, BigDecimal right) {
        if (left == null || right == null) return null;
        return left.subtract(right).setScale(2, RoundingMode.HALF_UP);
    }
}
