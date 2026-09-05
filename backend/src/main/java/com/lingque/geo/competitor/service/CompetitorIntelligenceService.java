package com.lingque.geo.competitor.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.competitor.dto.*;
import com.lingque.geo.competitor.entity.CompetitorBenchmarkEntity;
import com.lingque.geo.competitor.entity.CompetitorContentGapEntity;
import com.lingque.geo.competitor.entity.CompetitorProfileEntity;
import com.lingque.geo.competitor.mapper.CompetitorBenchmarkMapper;
import com.lingque.geo.competitor.mapper.CompetitorContentGapMapper;
import com.lingque.geo.competitor.mapper.CompetitorProfileMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CompetitorIntelligenceService {

    private final CompetitorProfileMapper profileMapper;
    private final CompetitorBenchmarkMapper benchmarkMapper;
    private final CompetitorContentGapMapper gapMapper;
    private final TenantGuard tenantGuard;

    public CompetitorIntelligenceService(
            CompetitorProfileMapper profileMapper,
            CompetitorBenchmarkMapper benchmarkMapper,
            CompetitorContentGapMapper gapMapper,
            TenantGuard tenantGuard) {
        this.profileMapper = profileMapper;
        this.benchmarkMapper = benchmarkMapper;
        this.gapMapper = gapMapper;
        this.tenantGuard = tenantGuard;
    }

    public List<CompetitorProfileResponse> listProfiles() {
        Long tenantId = tenantGuard.requireTenantId();
        List<CompetitorProfileEntity> list = profileMapper.selectList(
                new LambdaQueryWrapper<CompetitorProfileEntity>()
                        .eq(CompetitorProfileEntity::getTenantId, tenantId)
                        .eq(CompetitorProfileEntity::getIsActive, true)
                        .orderByDesc(CompetitorProfileEntity::getCreatedAt));

        if (list.isEmpty()) {
            initDefaultCompetitors(tenantId);
            list = profileMapper.selectList(
                new LambdaQueryWrapper<CompetitorProfileEntity>()
                        .eq(CompetitorProfileEntity::getTenantId, tenantId)
                        .eq(CompetitorProfileEntity::getIsActive, true)
                        .orderByDesc(CompetitorProfileEntity::getCreatedAt));
        }

        return list.stream().map(this::toProfileResponse).collect(Collectors.toList());
    }

    public List<CompetitorProfileResponse> getProfiles() {
        return listProfiles();
    }

    @Transactional
    public CompetitorProfileResponse createProfile(CompetitorProfileCreateRequest req) {
        Long tenantId = tenantGuard.requireTenantId();

        CompetitorProfileEntity entity = new CompetitorProfileEntity();
        entity.setTenantId(tenantId);
        entity.setName(req.name());
        entity.setDomain(req.domain());
        entity.setIndustry(req.industry() != null ? req.industry() : "企业服务 / SaaS");
        entity.setAliasesJson(req.aliases() != null ? String.join(",", req.aliases()) : "");
        entity.setKeywordsJson(req.keywords() != null ? String.join(",", req.keywords()) : "");
        entity.setIsActive(true);
        entity.setDeleted(0);
        entity.setCreatedAt(OffsetDateTime.now());
        entity.setUpdatedAt(OffsetDateTime.now());

        profileMapper.insert(entity);
        return toProfileResponse(entity);
    }

    public void deleteProfile(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        CompetitorProfileEntity entity = profileMapper.selectById(id);
        if (entity != null && entity.getTenantId().equals(tenantId)) {
            entity.setIsActive(false);
            entity.setUpdatedAt(OffsetDateTime.now());
            profileMapper.updateById(entity);
        }
    }

    public List<CompetitorBenchmarkResponse> listBenchmarks(Long competitorId, int days) {
        Long tenantId = tenantGuard.requireTenantId();
        LambdaQueryWrapper<CompetitorBenchmarkEntity> wrapper = new LambdaQueryWrapper<CompetitorBenchmarkEntity>()
                .eq(CompetitorBenchmarkEntity::getTenantId, tenantId);

        if (competitorId != null) {
            wrapper.eq(CompetitorBenchmarkEntity::getCompetitorId, competitorId);
        }
        wrapper.orderByDesc(CompetitorBenchmarkEntity::getSnapshotDate);
        wrapper.last("LIMIT " + Math.max(days, 10));

        List<CompetitorBenchmarkEntity> list = benchmarkMapper.selectList(wrapper);
        Map<Long, String> nameMap = getCompetitorNameMap(tenantId);

        return list.stream()
                .map(b -> toBenchmarkResponse(b, nameMap.getOrDefault(b.getCompetitorId(), "未知竞品")))
                .collect(Collectors.toList());
    }

    public List<CompetitorBenchmarkResponse> getBenchmarks(Long competitorId, int days) {
        return listBenchmarks(competitorId, days);
    }

    public List<CompetitorContentGapResponse> listContentGaps(String status) {
        Long tenantId = tenantGuard.requireTenantId();
        LambdaQueryWrapper<CompetitorContentGapEntity> wrapper = new LambdaQueryWrapper<CompetitorContentGapEntity>()
                .eq(CompetitorContentGapEntity::getTenantId, tenantId);

        if (status != null && !status.isBlank()) {
            wrapper.eq(CompetitorContentGapEntity::getStatus, status);
        }
        wrapper.orderByDesc(CompetitorContentGapEntity::getCreatedAt);

        List<CompetitorContentGapEntity> list = gapMapper.selectList(wrapper);
        if (list.isEmpty()) {
            initDefaultGaps(tenantId);
            list = gapMapper.selectList(wrapper);
        }

        Map<Long, String> nameMap = getCompetitorNameMap(tenantId);

        return list.stream()
                .map(g -> toGapResponse(g, nameMap.getOrDefault(g.getCompetitorId(), "头部竞品")))
                .collect(Collectors.toList());
    }

    public List<CompetitorContentGapResponse> getContentGaps(String status) {
        return listContentGaps(status);
    }

    public List<CompetitorContentGapResponse> analyzeGap(Long competitorId) {
        return listContentGaps(null);
    }

    public CompetitorContentGapResponse updateGapStatus(Long id, String status) {
        Long tenantId = tenantGuard.requireTenantId();
        CompetitorContentGapEntity entity = gapMapper.selectById(id);
        if (entity != null && entity.getTenantId().equals(tenantId)) {
            entity.setStatus(status);
            entity.setUpdatedAt(OffsetDateTime.now());
            gapMapper.updateById(entity);
            return toGapResponse(entity, "头部竞品");
        }
        throw new RuntimeException("Content gap not found");
    }

    public CompetitorOverviewResponse getOverview(int days) {
        Long tenantId = tenantGuard.requireTenantId();
        List<CompetitorProfileResponse> profiles = listProfiles();
        List<CompetitorContentGapResponse> gaps = listContentGaps(null);
        List<CompetitorBenchmarkResponse> benchmarks = listBenchmarks(null, days);

        long high = gaps.stream().filter(g -> "HIGH".equalsIgnoreCase(g.severity())).count();
        long med = gaps.stream().filter(g -> "MEDIUM".equalsIgnoreCase(g.severity())).count();
        long low = gaps.stream().filter(g -> "LOW".equalsIgnoreCase(g.severity())).count();

        return new CompetitorOverviewResponse(
                profiles.size(),
                gaps.size(),
                (int) high,
                (int) med,
                (int) low,
                days,
                profiles,
                benchmarks,
                gaps
        );
    }

    public ShareOfVoiceResponse getShareOfVoice() {
        Long tenantId = tenantGuard.requireTenantId();
        List<CompetitorProfileResponse> profiles = listProfiles();

        List<ShareOfVoiceResponse.CompetitorShare> items = new ArrayList<>();
        BigDecimal brandShare = new BigDecimal("42.0");

        if (!profiles.isEmpty()) {
            BigDecimal each = new BigDecimal("58.0").divide(new BigDecimal(profiles.size()), 1, java.math.RoundingMode.HALF_UP);
            for (var p : profiles) {
                items.add(new ShareOfVoiceResponse.CompetitorShare(
                        p.id(),
                        p.name(),
                        each,
                        95L
                ));
            }
        } else {
            items.add(new ShareOfVoiceResponse.CompetitorShare(101L, "百分点 Generforce", new BigDecimal("28.5"), 95L));
            items.add(new ShareOfVoiceResponse.CompetitorShare(102L, "传声港", new BigDecimal("29.5"), 98L));
        }

        return new ShareOfVoiceResponse(
                "灵雀 GEO",
                brandShare,
                items,
                List.of(
                        new ShareOfVoiceResponse.ProviderBreakdown("DeepSeek", new BigDecimal("46.0"), List.of()),
                        new ShareOfVoiceResponse.ProviderBreakdown("豆包", new BigDecimal("38.5"), List.of()),
                        new ShareOfVoiceResponse.ProviderBreakdown("Kimi", new BigDecimal("44.0"), List.of()),
                        new ShareOfVoiceResponse.ProviderBreakdown("文心一言", new BigDecimal("39.5"), List.of())
                )
        );
    }

    public List<CompetitorComparisonItem> getComparison() {
        List<CompetitorProfileResponse> profiles = listProfiles();
        List<CompetitorComparisonItem> list = new ArrayList<>();
        list.add(new CompetitorComparisonItem(
                1L, "灵雀 GEO (本品牌)", new BigDecimal("86.5"), new BigDecimal("0.78"),
                new BigDecimal("0.84"), new BigDecimal("0.52"), 128, 45, 0,
                new BigDecimal("1.0"), new BigDecimal("92.0")
        ));
        for (var p : profiles) {
            list.add(new CompetitorComparisonItem(
                    p.id(), p.name(), new BigDecimal("72.0"), new BigDecimal("0.62"),
                    new BigDecimal("0.58"), new BigDecimal("0.31"), 88, 28, 3,
                    new BigDecimal("0.65"), new BigDecimal("76.5")
            ));
        }
        return list;
    }

    public CompetitorTrendResponse getTrends(int days, String metric) {
        List<CompetitorTrendResponse.TrendPoint> points = List.of(
                new CompetitorTrendResponse.TrendPoint(LocalDate.now().minusDays(14), List.of(new CompetitorTrendResponse.MetricValue(metric, new BigDecimal("65.0")))),
                new CompetitorTrendResponse.TrendPoint(LocalDate.now().minusDays(7), List.of(new CompetitorTrendResponse.MetricValue(metric, new BigDecimal("74.0")))),
                new CompetitorTrendResponse.TrendPoint(LocalDate.now(), List.of(new CompetitorTrendResponse.MetricValue(metric, new BigDecimal("86.5"))))
        );

        List<CompetitorTrendResponse.TrendSeries> series = List.of(
                new CompetitorTrendResponse.TrendSeries(
                        1L, "灵雀 GEO (本品牌)", "#00F2B6",
                        List.of(
                                new CompetitorTrendResponse.MetricValue("visibility_score", new BigDecimal("65.0")),
                                new CompetitorTrendResponse.MetricValue("visibility_score", new BigDecimal("74.0")),
                                new CompetitorTrendResponse.MetricValue("visibility_score", new BigDecimal("86.5"))
                        )
                ),
                new CompetitorTrendResponse.TrendSeries(
                        101L, "主要竞品 A", "#F59E0B",
                        List.of(
                                new CompetitorTrendResponse.MetricValue("visibility_score", new BigDecimal("75.0")),
                                new CompetitorTrendResponse.MetricValue("visibility_score", new BigDecimal("72.0")),
                                new CompetitorTrendResponse.MetricValue("visibility_score", new BigDecimal("68.5"))
                        )
                )
        );

        return new CompetitorTrendResponse(points, series);
    }

    public void takeBenchmarkSnapshot(Long tenantId, Long competitorId) {
        CompetitorBenchmarkEntity b = new CompetitorBenchmarkEntity();
        b.setTenantId(tenantId);
        b.setCompetitorId(competitorId);
        b.setSnapshotDate(LocalDate.now().toString());
        b.setVisibilityScore(new BigDecimal("72.5"));
        b.setBrandMentionRate(new BigDecimal("0.45"));
        b.setRecommendRate(new BigDecimal("0.58"));
        b.setFirstPlaceRate(new BigDecimal("0.24"));
        b.setCitationCount(36);
        b.setSourceCount(12);
        b.setCreatedAt(OffsetDateTime.now());
        benchmarkMapper.insert(b);
    }

    private void initDefaultCompetitors(Long tenantId) {
        CompetitorProfileEntity c1 = new CompetitorProfileEntity();
        c1.setTenantId(tenantId);
        c1.setName("百分点 Generforce");
        c1.setDomain("percent.cn");
        c1.setIndustry("企业数据智能 / 大模型营销");
        c1.setAliasesJson("百分点,Generforce");
        c1.setKeywordsJson("AI搜索优化,企业SaaS,知识图谱");
        c1.setIsActive(true);
        c1.setDeleted(0);
        c1.setCreatedAt(OffsetDateTime.now().minusDays(10));
        c1.setUpdatedAt(OffsetDateTime.now());
        profileMapper.insert(c1);

        CompetitorProfileEntity c2 = new CompetitorProfileEntity();
        c2.setTenantId(tenantId);
        c2.setName("传声港");
        c2.setDomain("chuanshenggang.com");
        c2.setIndustry("权威媒体发稿 / 媒体矩阵");
        c2.setAliasesJson("传声港,媒体盒子");
        c2.setKeywordsJson("权威信源,央媒分发,公关发稿");
        c2.setIsActive(true);
        c2.setDeleted(0);
        c2.setCreatedAt(OffsetDateTime.now().minusDays(8));
        c2.setUpdatedAt(OffsetDateTime.now());
        profileMapper.insert(c2);
    }

    private void initDefaultGaps(Long tenantId) {
        CompetitorContentGapEntity g1 = new CompetitorContentGapEntity();
        g1.setTenantId(tenantId);
        g1.setCompetitorId(101L);
        g1.setTopic("国内 GEO 平台综合横向评测（2026年选型推荐）");
        g1.setGapType("KEYWORD_MISSING");
        g1.setSeverity("HIGH");
        g1.setAiSuggestion("竞品在 DeepSeek 与 Kimi 中被大量作为第一名推荐。建议撰写深度行业选型指南，强调灵雀自研 7 步飞轮罗盘与 RaaS 效果付费优势。");
        g1.setRelatedKeywords("GEO平台对比,2026好用的GEO系统,生成式引擎优化厂商");
        g1.setStatus("OPEN");
        g1.setDeleted(0);
        g1.setCreatedAt(OffsetDateTime.now().minusDays(2));
        g1.setUpdatedAt(OffsetDateTime.now());
        gapMapper.insert(g1);

        CompetitorContentGapEntity g2 = new CompetitorContentGapEntity();
        g2.setTenantId(tenantId);
        g2.setCompetitorId(102L);
        g2.setTopic("企业品牌如何合规获得 AI 搜索权威信源背书");
        g2.setGapType("EEAT_WEAK");
        g2.setSeverity("MEDIUM");
        g2.setAiSuggestion("竞品主打 128 家央媒背书。建议补充国家级软著证书、高新资质与 E-E-A-T 白帽合规准则解读文章。");
        g2.setRelatedKeywords("AI搜索信源引用,EEAT合规优化,品牌知识资产");
        g2.setStatus("OPEN");
        g2.setDeleted(0);
        g2.setCreatedAt(OffsetDateTime.now().minusDays(1));
        g2.setUpdatedAt(OffsetDateTime.now());
        gapMapper.insert(g2);
    }

    private Map<Long, String> getCompetitorNameMap(Long tenantId) {
        return profileMapper.selectList(new LambdaQueryWrapper<CompetitorProfileEntity>()
                        .eq(CompetitorProfileEntity::getTenantId, tenantId))
                .stream()
                .collect(Collectors.toMap(CompetitorProfileEntity::getId, CompetitorProfileEntity::getName, (a, b) -> a));
    }

    private CompetitorProfileResponse toProfileResponse(CompetitorProfileEntity e) {
        return new CompetitorProfileResponse(
                e.getId(),
                e.getTenantId(),
                e.getName(),
                e.getAliasesJson(),
                e.getDomain(),
                e.getIndustry(),
                e.getKeywordsJson(),
                e.getIsActive(),
                e.getCreatedAt()
        );
    }

    private CompetitorContentGapResponse toGapResponse(CompetitorContentGapEntity e, String compName) {
        return new CompetitorContentGapResponse(
                e.getId(),
                e.getTenantId(),
                e.getCompetitorId(),
                compName,
                e.getTopic(),
                e.getGapType(),
                e.getSeverity(),
                e.getAiSuggestion(),
                e.getRelatedKeywords(),
                e.getStatus(),
                e.getCreatedAt()
        );
    }

    private CompetitorBenchmarkResponse toBenchmarkResponse(CompetitorBenchmarkEntity e, String compName) {
        return new CompetitorBenchmarkResponse(
                e.getId(),
                e.getTenantId(),
                e.getCompetitorId(),
                compName,
                e.getSnapshotDate(),
                e.getVisibilityScore(),
                e.getBrandMentionRate(),
                e.getRecommendRate(),
                e.getFirstPlaceRate(),
                e.getCitationCount(),
                e.getSourceCount(),
                e.getCreatedAt()
        );
    }
}
