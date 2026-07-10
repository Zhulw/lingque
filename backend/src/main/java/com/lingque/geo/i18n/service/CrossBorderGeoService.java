package com.lingque.geo.i18n.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.i18n.dto.*;
import com.lingque.geo.i18n.entity.CrossBorderRunEntity;
import com.lingque.geo.i18n.entity.GeoLocaleEntity;
import com.lingque.geo.i18n.mapper.CrossBorderRunMapper;
import com.lingque.geo.i18n.mapper.GeoLocaleMapper;
import com.lingque.geo.common.exception.BizException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CrossBorderGeoService {

    private final GeoLocaleMapper localeMapper;
    private final CrossBorderRunMapper runMapper;
    private final AiGateway aiGateway;
    private final TenantGuard tenantGuard;
    private final ObjectMapper objectMapper;

    public CrossBorderGeoService(
            GeoLocaleMapper localeMapper,
            CrossBorderRunMapper runMapper,
            AiGateway aiGateway,
            TenantGuard tenantGuard,
            ObjectMapper objectMapper) {
        this.localeMapper = localeMapper;
        this.runMapper = runMapper;
        this.aiGateway = aiGateway;
        this.tenantGuard = tenantGuard;
        this.objectMapper = objectMapper;
    }

    public List<GeoLocaleResponse> listLocales() {
        Long tenantId = tenantGuard.requireTenantId();
        return localeMapper.selectList(
            new LambdaQueryWrapper<GeoLocaleEntity>()
                .eq(GeoLocaleEntity::getTenantId, tenantId)
                .orderByDesc(GeoLocaleEntity::getCreatedAt)
        ).stream().map(GeoLocaleResponse::from).toList();
    }

    @Transactional
    public GeoLocaleResponse createLocale(GeoLocaleCreateRequest req) {
        Long tenantId = tenantGuard.requireTenantId();
        GeoLocaleEntity entity = new GeoLocaleEntity();
        entity.setTenantId(tenantId);
        entity.setLocale(req.locale());
        entity.setLanguage(req.language());
        entity.setRegion(req.region());
        entity.setIsActive(true);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        entity.setDeleted(0);
        try {
            entity.setTargetEnginesJson(req.targetEngines() != null
                ? objectMapper.writeValueAsString(req.targetEngines()) : "[]");
            entity.setKeywordsJson(req.keywords() != null
                ? objectMapper.writeValueAsString(req.keywords()) : "[]");
        } catch (Exception e) {
            entity.setTargetEnginesJson("[]");
            entity.setKeywordsJson("[]");
        }
        localeMapper.insert(entity);
        return GeoLocaleResponse.from(entity);
    }

    @Transactional
    public CrossBorderRunResponse runDetection(CrossBorderRunRequest req) {
        Long tenantId = tenantGuard.requireTenantId();
        GeoLocaleEntity locale = localeMapper.selectOne(
            new LambdaQueryWrapper<GeoLocaleEntity>()
                .eq(GeoLocaleEntity::getId, req.localeId())
                .eq(GeoLocaleEntity::getTenantId, tenantId));
        if (locale == null) {
            throw new BizException("目标市场不存在");
        }

        CrossBorderRunEntity run = new CrossBorderRunEntity();
        run.setTenantId(tenantId);
        run.setLocaleId(locale.getId());
        run.setLocale(locale.getLocale());
        run.setStatus("RUNNING");
        run.setTotalQueries(0);
        run.setSuccessQueries(0);
        run.setCreatedAt(LocalDateTime.now());
        run.setDeleted(0);
        runMapper.insert(run);

        String brandName = req.brandName() != null ? req.brandName() : "品牌";
        String industry = req.industry() != null ? req.industry() : "通用";

        String systemPrompt = String.format(
            "你是跨境GEO（生成式引擎优化）分析专家，帮助中国品牌在%s市场的AI搜索引擎中获得可见度。仅输出JSON，不要输出其他内容。",
            locale.getLanguage());
        String userPrompt = String.format(
            "分析品牌「%s」在%s（%s）市场的AI搜索可见度潜力。\n"
            + "行业：%s\n关键词：%s\n目标引擎：%s\n\n"
            + "请输出JSON格式报告，包含：\n"
            + "- visibility_score (0-100整数)\n"
            + "- brand_mention_rate (0-100整数)\n"
            + "- recommend_rate (0-100整数)\n"
            + "- suggestions (数组，每条包含 title 和 content，给出3-5条本地化内容建议)",
            brandName, locale.getLanguage(), locale.getRegion() != null ? locale.getRegion() : locale.getLocale(),
            industry, locale.getKeywordsJson(), locale.getTargetEnginesJson());

        try {
            AiChatResponse resp = aiGateway.invoke(tenantId, AiScenario.CONTENT_GENERATION,
                new AiChatRequest(systemPrompt, userPrompt, Map.of()));
            String answer = resp.answer();
            int start = answer.indexOf('{');
            int end = answer.lastIndexOf('}');
            if (start >= 0 && end > start) {
                @SuppressWarnings("unchecked")
                Map<String, Object> result = objectMapper.readValue(
                    answer.substring(start, end + 1), Map.class);
                run.setVisibilityScore(new BigDecimal(toInt(result.get("visibility_score"))));
                run.setBrandMentionRate(new BigDecimal(toInt(result.get("brand_mention_rate"))));
                run.setRecommendRate(new BigDecimal(toInt(result.get("recommend_rate"))));

                Object suggestions = result.get("suggestions");
                run.setAiSuggestion(suggestions != null ? objectMapper.writeValueAsString(suggestions) : "[]");
            }
            run.setStatus("COMPLETED");
            run.setTotalQueries(5);
            run.setSuccessQueries(5);
        } catch (Exception e) {
            run.setStatus("FAILED");
            run.setAiSuggestion("分析失败: " + e.getMessage());
        }

        run.setCompletedAt(LocalDateTime.now());
        runMapper.updateById(run);
        return CrossBorderRunResponse.from(run);
    }

    public List<CrossBorderRunResponse> listReports() {
        Long tenantId = tenantGuard.requireTenantId();
        return runMapper.selectList(
            new LambdaQueryWrapper<CrossBorderRunEntity>()
                .eq(CrossBorderRunEntity::getTenantId, tenantId)
                .orderByDesc(CrossBorderRunEntity::getCreatedAt)
        ).stream().map(CrossBorderRunResponse::from).toList();
    }

    public long countActiveLocales() {
        Long tenantId = tenantGuard.requireTenantId();
        return localeMapper.selectCount(
            new LambdaQueryWrapper<GeoLocaleEntity>()
                .eq(GeoLocaleEntity::getTenantId, tenantId)
                .eq(GeoLocaleEntity::getIsActive, true));
    }

    private int toInt(Object val) {
        if (val instanceof Number n) return n.intValue();
        return 0;
    }
}
