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
import com.lingque.geo.visibility.entity.VisibilityRun;
import com.lingque.geo.visibility.mapper.VisibilityRunMapper;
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

    public CompetitorIntelligenceService(
            CompetitorProfileMapper profileMapper,
            CompetitorBenchmarkMapper benchmarkMapper,
            CompetitorContentGapMapper gapMapper,
            VisibilityRunMapper visibilityRunMapper,
            AiGateway aiGateway,
            TenantGuard tenantGuard,
            ObjectMapper objectMapper) {
        this.profileMapper = profileMapper;
        this.benchmarkMapper = benchmarkMapper;
        this.gapMapper = gapMapper;
        this.visibilityRunMapper = visibilityRunMapper;
        this.aiGateway = aiGateway;
        this.tenantGuard = tenantGuard;
        this.objectMapper = objectMapper;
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
                .eq(VisibilityRun::getStatus, "COMPLETED")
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
                .eq(VisibilityRun::getStatus, "COMPLETED")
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
}
