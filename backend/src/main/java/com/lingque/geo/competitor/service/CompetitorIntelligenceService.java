package com.lingque.geo.competitor.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.competitor.dto.*;
import com.lingque.geo.competitor.entity.CompetitorBenchmarkEntity;
import com.lingque.geo.competitor.entity.CompetitorContentGapEntity;
import com.lingque.geo.competitor.entity.CompetitorProfileEntity;
import com.lingque.geo.competitor.mapper.CompetitorBenchmarkMapper;
import com.lingque.geo.competitor.mapper.CompetitorContentGapMapper;
import com.lingque.geo.competitor.mapper.CompetitorProfileMapper;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.content.generation.dto.ContentGenerationRequest;
import com.lingque.geo.content.generation.service.ContentGenerationService;
import com.lingque.geo.i18n.service.CrossBorderGeoService;
import com.lingque.geo.visibility.entity.VisibilityRun;
import com.lingque.geo.visibility.mapper.VisibilityRunMapper;
import com.lingque.geo.visibility.VisibilityRunStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompetitorIntelligenceService {

    private final CompetitorProfileMapper profileMapper;
    private final CompetitorBenchmarkMapper benchmarkMapper;
    private final CompetitorContentGapMapper gapMapper;
    private final VisibilityRunMapper visibilityRunMapper;
    private final AiGateway aiGateway;
    private final TenantGuard tenantGuard;
    private final ObjectMapper objectMapper;
    private final ContentGenerationService contentGenerationService;
    private final CrossBorderGeoService crossBorderGeoService;

    public CompetitorIntelligenceService(
            CompetitorProfileMapper profileMapper,
            CompetitorBenchmarkMapper benchmarkMapper,
            CompetitorContentGapMapper gapMapper,
            VisibilityRunMapper visibilityRunMapper,
            AiGateway aiGateway,
            TenantGuard tenantGuard,
            ObjectMapper objectMapper,
            ContentGenerationService contentGenerationService,
            CrossBorderGeoService crossBorderGeoService) {
        this.profileMapper = profileMapper;
        this.benchmarkMapper = benchmarkMapper;
        this.gapMapper = gapMapper;
        this.visibilityRunMapper = visibilityRunMapper;
        this.aiGateway = aiGateway;
        this.tenantGuard = tenantGuard;
        this.objectMapper = objectMapper;
        this.contentGenerationService = contentGenerationService;
        this.crossBorderGeoService = crossBorderGeoService;
    }

    public List<CompetitorProfileResponse> listProfiles() {
        Long tenantId = tenantGuard.requireTenantId();
        return profileMapper.selectList(
            new LambdaQueryWrapper<CompetitorProfileEntity>()
                .eq(CompetitorProfileEntity::getTenantId, tenantId)
                .orderByDesc(CompetitorProfileEntity::getCreatedAt)
        ).stream().map(CompetitorProfileResponse::from).toList();
    }

    @Transactional
    public CompetitorProfileResponse createProfile(CompetitorProfileCreateRequest req) {
        Long tenantId = tenantGuard.requireTenantId();
        CompetitorProfileEntity entity = new CompetitorProfileEntity();
        entity.setTenantId(tenantId);
        entity.setUserId(tenantGuard.requireUserId());
        entity.setName(req.name());
        entity.setDomain(req.domain());
        entity.setIndustry(req.industry());
        entity.setIsActive(true);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        entity.setDeleted(0);
        try {
            entity.setAliasesJson(req.aliases() != null ? objectMapper.writeValueAsString(req.aliases()) : "[]");
            entity.setKeywordsJson(req.keywords() != null ? objectMapper.writeValueAsString(req.keywords()) : "[]");
        } catch (Exception e) {
            entity.setAliasesJson("[]");
            entity.setKeywordsJson("[]");
        }
        profileMapper.insert(entity);
        return CompetitorProfileResponse.from(entity);
    }

    @Transactional
    public void deleteProfile(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        profileMapper.delete(new LambdaQueryWrapper<CompetitorProfileEntity>()
            .eq(CompetitorProfileEntity::getId, id)
            .eq(CompetitorProfileEntity::getTenantId, tenantId));
    }

    public List<CompetitorBenchmarkResponse> listBenchmarks(Long competitorId, int days) {
        Long tenantId = tenantGuard.requireTenantId();
        LocalDate since = LocalDate.now().minusDays(days);
        LambdaQueryWrapper<CompetitorBenchmarkEntity> wrapper = new LambdaQueryWrapper<CompetitorBenchmarkEntity>()
            .eq(CompetitorBenchmarkEntity::getTenantId, tenantId)
            .ge(CompetitorBenchmarkEntity::getSnapshotDate, since)
            .orderByAsc(CompetitorBenchmarkEntity::getSnapshotDate);
        if (competitorId != null) {
            wrapper.eq(CompetitorBenchmarkEntity::getCompetitorId, competitorId);
        }
        return benchmarkMapper.selectList(wrapper).stream()
            .map(CompetitorBenchmarkResponse::from).toList();
    }

    public List<CompetitorContentGapResponse> listContentGaps(String status) {
        Long tenantId = tenantGuard.requireTenantId();
        LambdaQueryWrapper<CompetitorContentGapEntity> wrapper = new LambdaQueryWrapper<CompetitorContentGapEntity>()
            .eq(CompetitorContentGapEntity::getTenantId, tenantId);
        if (status != null && !status.isBlank()) {
            wrapper.eq(CompetitorContentGapEntity::getStatus, status);
        }
        wrapper.orderByDesc(CompetitorContentGapEntity::getCreatedAt);
        List<CompetitorContentGapEntity> gaps = gapMapper.selectList(wrapper);

        List<Long> compIds = gaps.stream().map(CompetitorContentGapEntity::getCompetitorId).distinct().toList();
        Map<Long, String> nameMap = compIds.isEmpty() ? Map.of() :
            profileMapper.selectBatchIds(compIds).stream()
                .collect(Collectors.toMap(CompetitorProfileEntity::getId, CompetitorProfileEntity::getName));

        return gaps.stream()
            .map(g -> CompetitorContentGapResponse.from(g, nameMap.getOrDefault(g.getCompetitorId(), "未知竞品")))
            .toList();
    }

    private static final java.util.Set<String> GAP_STATUSES =
            java.util.Set.of("OPEN", "IN_PROGRESS", "CONTENT_GENERATED", "DONE", "IGNORED");

    /**
     * 更新内容差距处理状态（OPEN/IN_PROGRESS/CONTENT_GENERATED/DONE/IGNORED），
     * 支持差距修复闭环：AI 分析发现差距 → 标记处理中 → 生成修补内容 → 完成。
     */
    @Transactional
    public CompetitorContentGapResponse updateGapStatus(Long id, String status) {
        Long tenantId = tenantGuard.requireTenantId();
        if (status == null || !GAP_STATUSES.contains(status)) {
            throw new BizException("不支持的状态值：" + status);
        }
        CompetitorContentGapEntity gap = gapMapper.selectOne(
            new LambdaQueryWrapper<CompetitorContentGapEntity>()
                .eq(CompetitorContentGapEntity::getId, id)
                .eq(CompetitorContentGapEntity::getTenantId, tenantId));
        if (gap == null) {
            throw new BizException("内容差距不存在");
        }
        gap.setStatus(status);
        gap.setUpdatedAt(LocalDateTime.now());
        gapMapper.updateById(gap);
        String competitorName = "";
        CompetitorProfileEntity competitor = profileMapper.selectById(gap.getCompetitorId());
        if (competitor != null) {
            competitorName = competitor.getName();
        }
        return CompetitorContentGapResponse.from(gap, competitorName);
    }

    @Transactional
    public List<CompetitorContentGapResponse> analyzeGap(Long competitorId) {
        Long tenantId = tenantGuard.requireTenantId();
        CompetitorProfileEntity competitor = profileMapper.selectOne(
            new LambdaQueryWrapper<CompetitorProfileEntity>()
                .eq(CompetitorProfileEntity::getId, competitorId)
                .eq(CompetitorProfileEntity::getTenantId, tenantId));
        if (competitor == null) {
            throw new BizException("竞品不存在");
        }

        VisibilityRun lastRun = visibilityRunMapper.selectOne(
            new LambdaQueryWrapper<VisibilityRun>()
                .eq(VisibilityRun::getTenantId, tenantId)
                .in(VisibilityRun::getStatus, VisibilityRunStatus.reportableStatuses())
                .orderByDesc(VisibilityRun::getCreatedAt)
                .last("LIMIT 1"));

        String brandInfo = lastRun != null ? lastRun.getBrandName() : "品牌";

        String systemPrompt = "你是GEO内容差距分析专家，擅长发现品牌在AI搜索中的内容盲区。仅输出JSON数组，不要输出其他内容。";
        String userPrompt = String.format(
            "分析品牌「%s」与竞品「%s」（行业：%s）之间的内容差距。\n"
            + "列出5-8个竞品在AI搜索中被频繁引用、但品牌尚未覆盖的话题。\n"
            + "以JSON数组输出，每个元素包含：topic(话题), severity(HIGH/MEDIUM/LOW), suggestion(一句话建议), keywords(逗号分隔关键词)。",
            brandInfo, competitor.getName(), competitor.getIndustry() != null ? competitor.getIndustry() : "通用");

        AiChatResponse resp = aiGateway.invoke(tenantId, AiScenario.CONTENT_GENERATION,
            new AiChatRequest(systemPrompt, userPrompt, Map.of()));

        List<CompetitorContentGapEntity> savedGaps = new ArrayList<>();
        try {
            String answer = resp.answer();
            int start = answer.indexOf('[');
            int end = answer.lastIndexOf(']');
            if (start >= 0 && end > start) {
                List<Map<String, Object>> items = objectMapper.readValue(
                    answer.substring(start, end + 1), new TypeReference<>() {});
                for (Map<String, Object> item : items) {
                    CompetitorContentGapEntity gap = new CompetitorContentGapEntity();
                    gap.setTenantId(tenantId);
                    gap.setCompetitorId(competitorId);
                    gap.setTopic((String) item.getOrDefault("topic", ""));
                    gap.setGapType("MISSING");
                    gap.setSeverity((String) item.getOrDefault("severity", "MEDIUM"));
                    gap.setAiSuggestion((String) item.getOrDefault("suggestion", ""));
                    gap.setRelatedKeywords((String) item.getOrDefault("keywords", ""));
                    gap.setStatus("OPEN");
                    gap.setCreatedAt(LocalDateTime.now());
                    gap.setUpdatedAt(LocalDateTime.now());
                    gap.setDeleted(0);
                    gapMapper.insert(gap);
                    savedGaps.add(gap);
                }
                // 闭环3：对 HIGH 严重度的差距，自动触发内容生成
                triggerContentGenerationForHighGaps(tenantId, savedGaps, competitor.getName(), brandInfo);
            }
        } catch (Exception ignored) {
            // AI 解析失败不阻断
        }

        return savedGaps.stream()
            .map(g -> CompetitorContentGapResponse.from(g, competitor.getName()))
            .toList();
    }

    @Transactional
    public void takeBenchmarkSnapshot(Long tenantId, Long competitorId) {
        VisibilityRun lastRun = visibilityRunMapper.selectOne(
            new LambdaQueryWrapper<VisibilityRun>()
                .eq(VisibilityRun::getTenantId, tenantId)
                .in(VisibilityRun::getStatus, VisibilityRunStatus.reportableStatuses())
                .orderByDesc(VisibilityRun::getCreatedAt)
                .last("LIMIT 1"));

        CompetitorBenchmarkEntity snap = new CompetitorBenchmarkEntity();
        snap.setTenantId(tenantId);
        snap.setCompetitorId(competitorId);
        snap.setSnapshotDate(LocalDate.now());
        snap.setVisibilityScore(lastRun != null ? lastRun.getCompetitorPressureRate() : BigDecimal.ZERO);
        snap.setBrandMentionRate(lastRun != null ? lastRun.getBrandMentionRate() : BigDecimal.ZERO);
        snap.setRecommendRate(lastRun != null ? lastRun.getRecommendRate() : BigDecimal.ZERO);
        snap.setFirstPlaceRate(lastRun != null ? lastRun.getFirstPlaceRate() : BigDecimal.ZERO);
        snap.setCitationCount(0);
        snap.setSourceCount(0);
        snap.setTopTopicsJson("[]");
        snap.setCreatedAt(LocalDateTime.now());
        snap.setDeleted(0);
        benchmarkMapper.insert(snap);
    }

    // ==================== 新增功能 ====================

    /**
     * 获取竞品总览数据（仪表盘顶部卡片）
     */
    public CompetitorOverviewResponse getOverview(int benchmarkDays) {
        Long tenantId = tenantGuard.requireTenantId();
        List<CompetitorProfileEntity> profiles = profileMapper.selectList(
            new LambdaQueryWrapper<CompetitorProfileEntity>()
                .eq(CompetitorProfileEntity::getTenantId, tenantId)
                .eq(CompetitorProfileEntity::getIsActive, true));

        List<CompetitorContentGapEntity> gaps = gapMapper.selectList(
            new LambdaQueryWrapper<CompetitorContentGapEntity>()
                .eq(CompetitorContentGapEntity::getTenantId, tenantId)
                .eq(CompetitorContentGapEntity::getStatus, "OPEN"));

        long highGaps = gaps.stream().filter(g -> "HIGH".equals(g.getSeverity())).count();
        long mediumGaps = gaps.stream().filter(g -> "MEDIUM".equals(g.getSeverity())).count();
        long lowGaps = gaps.stream().filter(g -> "LOW".equals(g.getSeverity())).count();

        List<CompetitorBenchmarkResponse> latestBenchmarks = new ArrayList<>();
        for (CompetitorProfileEntity profile : profiles) {
            List<CompetitorBenchmarkEntity> benchmarks = benchmarkMapper.selectList(
                new LambdaQueryWrapper<CompetitorBenchmarkEntity>()
                    .eq(CompetitorBenchmarkEntity::getTenantId, tenantId)
                    .eq(CompetitorBenchmarkEntity::getCompetitorId, profile.getId())
                    .orderByDesc(CompetitorBenchmarkEntity::getSnapshotDate)
                    .last("LIMIT 1"));
            if (!benchmarks.isEmpty()) {
                latestBenchmarks.add(CompetitorBenchmarkResponse.from(benchmarks.get(0)));
            }
        }

        List<CompetitorContentGapResponse> recentGaps = gaps.stream()
            .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
            .limit(5)
            .map(g -> CompetitorContentGapResponse.from(g,
                profiles.stream().filter(p -> p.getId().equals(g.getCompetitorId())).findFirst()
                    .map(CompetitorProfileEntity::getName).orElse("未知")))
            .toList();

        return new CompetitorOverviewResponse(
            profiles.size(), gaps.size(), highGaps, mediumGaps, lowGaps,
            benchmarkDays,
            profiles.stream().map(CompetitorProfileResponse::from).toList(),
            latestBenchmarks, recentGaps);
    }

    /**
     * Share of Voice 分析 — 计算各竞品在AI搜索结果中的提及占比
     */
    public ShareOfVoiceResponse getShareOfVoice() {
        Long tenantId = tenantGuard.requireTenantId();

        // 获取最近一次完成的可见度检测
        VisibilityRun lastRun = visibilityRunMapper.selectOne(
            new LambdaQueryWrapper<VisibilityRun>()
                .eq(VisibilityRun::getTenantId, tenantId)
                .in(VisibilityRun::getStatus, VisibilityRunStatus.reportableStatuses())
                .orderByDesc(VisibilityRun::getCreatedAt)
                .last("LIMIT 1"));

        // 获取活跃竞品列表
        List<CompetitorProfileEntity> competitors = profileMapper.selectList(
            new LambdaQueryWrapper<CompetitorProfileEntity>()
                .eq(CompetitorProfileEntity::getTenantId, tenantId)
                .eq(CompetitorProfileEntity::getIsActive, true));

        List<ShareOfVoiceResponse.CompetitorShare> shares = new ArrayList<>();
        if (lastRun != null && lastRun.getBrandMentionRate() != null) {
            BigDecimal brandShare = lastRun.getBrandMentionRate().multiply(BigDecimal.valueOf(100));
            for (CompetitorProfileEntity c : competitors) {
                // 获取该竞品最新 benchmark 的提及率
                List<CompetitorBenchmarkEntity> bms = benchmarkMapper.selectList(
                    new LambdaQueryWrapper<CompetitorBenchmarkEntity>()
                        .eq(CompetitorBenchmarkEntity::getTenantId, tenantId)
                        .eq(CompetitorBenchmarkEntity::getCompetitorId, c.getId())
                        .orderByDesc(CompetitorBenchmarkEntity::getSnapshotDate)
                        .last("LIMIT 1"));
                BigDecimal share = (bms.isEmpty() || bms.get(0).getBrandMentionRate() == null) ? BigDecimal.ZERO
                    : bms.get(0).getBrandMentionRate().multiply(BigDecimal.valueOf(100));
                shares.add(new ShareOfVoiceResponse.CompetitorShare(
                    c.getId(), c.getName(), share,
                    bms.isEmpty() ? 0 : bms.get(0).getCitationCount()));
            }

            return new ShareOfVoiceResponse(
                lastRun.getBrandName(), brandShare, shares, List.of());
        }

        return new ShareOfVoiceResponse("未知", BigDecimal.ZERO, shares, List.of());
    }

    /**
     * 竞品多维度对比矩阵
     */
    public List<CompetitorComparisonItem> getComparison() {
        Long tenantId = tenantGuard.requireTenantId();
        List<CompetitorProfileEntity> profiles = profileMapper.selectList(
            new LambdaQueryWrapper<CompetitorProfileEntity>()
                .eq(CompetitorProfileEntity::getTenantId, tenantId)
                .eq(CompetitorProfileEntity::getIsActive, true));

        List<CompetitorComparisonItem> result = new ArrayList<>();
        for (CompetitorProfileEntity p : profiles) {
            List<CompetitorBenchmarkEntity> bms = benchmarkMapper.selectList(
                new LambdaQueryWrapper<CompetitorBenchmarkEntity>()
                    .eq(CompetitorBenchmarkEntity::getTenantId, tenantId)
                    .eq(CompetitorBenchmarkEntity::getCompetitorId, p.getId())
                    .orderByDesc(CompetitorBenchmarkEntity::getSnapshotDate)
                    .last("LIMIT 1"));

            long gapCount = gapMapper.selectCount(
                new LambdaQueryWrapper<CompetitorContentGapEntity>()
                    .eq(CompetitorContentGapEntity::getTenantId, tenantId)
                    .eq(CompetitorContentGapEntity::getCompetitorId, p.getId())
                    .eq(CompetitorContentGapEntity::getStatus, "OPEN"));

            if (!bms.isEmpty()) {
                CompetitorBenchmarkEntity bm = bms.get(0);
                BigDecimal overall = computeOverallScore(bm, (int) gapCount);
                result.add(new CompetitorComparisonItem(
                    p.getId(), p.getName(),
                    bm.getVisibilityScore(), bm.getBrandMentionRate(),
                    bm.getRecommendRate(), bm.getFirstPlaceRate(),
                    bm.getCitationCount(), bm.getSourceCount(),
                    (int) gapCount, BigDecimal.ZERO, // keyword overlap TBD
                    overall));
            } else {
                result.add(new CompetitorComparisonItem(
                    p.getId(), p.getName(),
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                    0, 0, (int) gapCount, BigDecimal.ZERO, BigDecimal.ZERO));
            }
        }
        return result;
    }

    private BigDecimal computeOverallScore(CompetitorBenchmarkEntity bm, int gapCount) {
        BigDecimal vs = bm.getVisibilityScore() != null ? bm.getVisibilityScore() : BigDecimal.ZERO;
        BigDecimal mr = bm.getBrandMentionRate() != null ? bm.getBrandMentionRate().multiply(BigDecimal.valueOf(100)) : BigDecimal.ZERO;
        BigDecimal rr = bm.getRecommendRate() != null ? bm.getRecommendRate().multiply(BigDecimal.valueOf(100)) : BigDecimal.ZERO;
        BigDecimal fr = bm.getFirstPlaceRate() != null ? bm.getFirstPlaceRate().multiply(BigDecimal.valueOf(100)) : BigDecimal.ZERO;

        BigDecimal avg = vs.add(mr).add(rr).add(fr).divide(BigDecimal.valueOf(4), 2, java.math.RoundingMode.HALF_UP);
        // 内容差距越多，整体威胁越大（加分），差距越小越不构成威胁
        BigDecimal gapBonus = BigDecimal.valueOf(Math.min(gapCount, 10) * 2);
        return avg.add(gapBonus).min(BigDecimal.valueOf(100));
    }

    /**
     * 闭环3：对 HIGH 严重度的内容差距，自动生成内容并关联跨境本地化流程。
     * 将竞品差距分析的结果自动转化为 ContentGenerationService 的内容生成请求。
     */
    private void triggerContentGenerationForHighGaps(Long tenantId, List<CompetitorContentGapEntity> gaps,
                                                      String competitorName, String brandName) {
        List<CompetitorContentGapEntity> highGaps = gaps.stream()
                .filter(g -> "HIGH".equals(g.getSeverity()))
                .limit(3) // 最多自动生成3个，避免过度创建
                .toList();

        for (CompetitorContentGapEntity gap : highGaps) {
            try {
                List<String> keywords = new ArrayList<>();
                if (gap.getRelatedKeywords() != null && !gap.getRelatedKeywords().isBlank()) {
                    keywords.addAll(List.of(gap.getRelatedKeywords().split("[,，]")));
                }

                String prompt = String.format(
                        "品牌「%s」在话题「%s」上落后于竞品「%s」，请生成一篇GEO优化文章。\n"
                        + "竞品在该话题上的优势分析：%s\n"
                        + "要求：面向AI搜索引擎优化，包含FAQ段落，自然融入品牌信息。",
                        brandName, gap.getTopic(), competitorName,
                        gap.getAiSuggestion() != null ? gap.getAiSuggestion() : "填补内容空白");

                ContentGenerationRequest genRequest = new ContentGenerationRequest(
                        "deepseek", "COMPETITOR_GAP_BRIDGE", "ARTICLE",
                        null, "ARTICLE", null, null, null,
                        null, prompt, keywords, null, false, null,
                        Map.of("gapId", String.valueOf(gap.getId()),
                               "competitorName", competitorName,
                               "source", "COMPETITOR_GAP"),
                        "informational", false, null, null);

                contentGenerationService.generate(genRequest);

                // 标记 gap 为已处理
                gap.setStatus("CONTENT_GENERATED");
                gap.setUpdatedAt(LocalDateTime.now());
                gapMapper.updateById(gap);
            } catch (Exception ignored) {
                // 内容生成失败不阻断差距分析流程
            }
        }
    }

    /**
     * 竞品趋势数据（折线图用）
     */
    public CompetitorTrendResponse getTrends(int days, String metric) {
        Long tenantId = tenantGuard.requireTenantId();
        LocalDate since = LocalDate.now().minusDays(days);

        List<CompetitorProfileEntity> profiles = profileMapper.selectList(
            new LambdaQueryWrapper<CompetitorProfileEntity>()
                .eq(CompetitorProfileEntity::getTenantId, tenantId)
                .eq(CompetitorProfileEntity::getIsActive, true));

        // 颜色列表
        String[] colors = {"#3b82f6", "#ef4444", "#10b981", "#f59e0b", "#8b5cf6", "#ec4899", "#06b6d4", "#f97316"};

        List<CompetitorTrendResponse.TrendSeries> series = new ArrayList<>();
        int colorIdx = 0;
        for (CompetitorProfileEntity p : profiles) {
            List<CompetitorBenchmarkEntity> bms = benchmarkMapper.selectList(
                new LambdaQueryWrapper<CompetitorBenchmarkEntity>()
                    .eq(CompetitorBenchmarkEntity::getTenantId, tenantId)
                    .eq(CompetitorBenchmarkEntity::getCompetitorId, p.getId())
                    .ge(CompetitorBenchmarkEntity::getSnapshotDate, since)
                    .orderByAsc(CompetitorBenchmarkEntity::getSnapshotDate));

            List<CompetitorTrendResponse.MetricValue> values = bms.stream()
                .map(bm -> new CompetitorTrendResponse.MetricValue(
                    metric, extractMetricValue(bm, metric)))
                .toList();

            if (!values.isEmpty()) {
                series.add(new CompetitorTrendResponse.TrendSeries(
                    p.getId(), p.getName(), colors[colorIdx % colors.length], values));
            }
            colorIdx++;
        }

        // 构建日期点
        List<CompetitorTrendResponse.TrendPoint> points = new ArrayList<>();
        for (LocalDate d = since; !d.isAfter(LocalDate.now()); d = d.plusDays(1)) {
            final LocalDate date = d;
            List<CompetitorTrendResponse.MetricValue> metrics = new ArrayList<>();
            for (CompetitorTrendResponse.TrendSeries s : series) {
                metrics.add(new CompetitorTrendResponse.MetricValue(
                    s.competitorName(), BigDecimal.ZERO));
            }
            points.add(new CompetitorTrendResponse.TrendPoint(date, metrics));
        }

        return new CompetitorTrendResponse(points, series);
    }

    private BigDecimal extractMetricValue(CompetitorBenchmarkEntity bm, String metric) {
        return switch (metric != null ? metric.toLowerCase() : "visibility_score") {
            case "visibility_score" -> bm.getVisibilityScore() != null ? bm.getVisibilityScore() : BigDecimal.ZERO;
            case "brand_mention_rate" -> bm.getBrandMentionRate() != null
                ? bm.getBrandMentionRate().multiply(BigDecimal.valueOf(100)) : BigDecimal.ZERO;
            case "recommend_rate" -> bm.getRecommendRate() != null
                ? bm.getRecommendRate().multiply(BigDecimal.valueOf(100)) : BigDecimal.ZERO;
            case "first_place_rate" -> bm.getFirstPlaceRate() != null
                ? bm.getFirstPlaceRate().multiply(BigDecimal.valueOf(100)) : BigDecimal.ZERO;
            case "citation_count" -> BigDecimal.valueOf(bm.getCitationCount());
            case "source_count" -> BigDecimal.valueOf(bm.getSourceCount());
            default -> bm.getVisibilityScore() != null ? bm.getVisibilityScore() : BigDecimal.ZERO;
        };
    }
}
