package com.lingque.geo.i18n.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.article.entity.ArticleEntity;
import com.lingque.geo.article.mapper.ArticleMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.content.generation.dto.ContentGenerationRequest;
import com.lingque.geo.content.generation.dto.ContentGenerationResponse;
import com.lingque.geo.content.generation.service.ContentGenerationService;
import com.lingque.geo.i18n.dto.*;
import com.lingque.geo.i18n.entity.CrossBorderRunEntity;
import com.lingque.geo.i18n.entity.GeoLocaleEntity;
import com.lingque.geo.i18n.mapper.CrossBorderRunMapper;
import com.lingque.geo.i18n.mapper.GeoLocaleMapper;
import com.lingque.geo.common.exception.BizException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class CrossBorderGeoService {

    private final GeoLocaleMapper localeMapper;
    private final CrossBorderRunMapper runMapper;
    private final AiGateway aiGateway;
    private final TenantGuard tenantGuard;
    private final ObjectMapper objectMapper;
    private final ContentGenerationService contentGenerationService;
    private final ArticleMapper articleMapper;
    private final RegionalEngineMappingService regionalEngineMappingService;

    public CrossBorderGeoService(
            GeoLocaleMapper localeMapper,
            CrossBorderRunMapper runMapper,
            AiGateway aiGateway,
            TenantGuard tenantGuard,
            ObjectMapper objectMapper,
            ContentGenerationService contentGenerationService,
            ArticleMapper articleMapper,
            RegionalEngineMappingService regionalEngineMappingService) {
        this.localeMapper = localeMapper;
        this.runMapper = runMapper;
        this.aiGateway = aiGateway;
        this.tenantGuard = tenantGuard;
        this.objectMapper = objectMapper;
        this.contentGenerationService = contentGenerationService;
        this.articleMapper = articleMapper;
        this.regionalEngineMappingService = regionalEngineMappingService;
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

        List<String> recommendedEngines = regionalEngineMappingService.getRecommendedEngines(
            locale.getRegion(), locale.getLocale());
        String primaryEngine = recommendedEngines.isEmpty() ? "deepseek" : recommendedEngines.get(0);

        String systemPrompt = String.format(
            "你是跨境GEO（生成式引擎优化）分析专家，帮助中国品牌在%s市场的AI搜索引擎中获得可见度。仅输出JSON，不要输出其他内容。",
            locale.getLanguage());
        String userPrompt = String.format(
            "分析品牌「%s」在%s（%s）市场的AI搜索可见度潜力。\n"
            + "行业：%s\n关键词：%s\n区域推荐引擎：%s\n目标引擎：%s\n\n"
            + "请输出JSON格式报告，包含：\n"
            + "- visibility_score (0-100整数)\n"
            + "- brand_mention_rate (0-100整数)\n"
            + "- recommend_rate (0-100整数)\n"
            + "- suggestions (数组，每条包含 title 和 content，给出3-5条本地化内容建议)\n"
            + "- competitor_analysis (数组，分析3个当地主要竞品在AI搜索中的表现)",
            brandName, locale.getLanguage(), locale.getRegion() != null ? locale.getRegion() : locale.getLocale(),
            industry, locale.getKeywordsJson(), recommendedEngines, locale.getTargetEnginesJson());

        try {
            AiChatResponse resp = aiGateway.invoke(tenantId, AiScenario.CONTENT_GENERATION,
                new AiChatRequest(systemPrompt, userPrompt, Map.of()), primaryEngine);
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
                
                Object competitorAnalysis = result.get("competitor_analysis");
                if (competitorAnalysis != null) {
                    try {
                        run.setResultJson(objectMapper.writeValueAsString(competitorAnalysis));
                    } catch (Exception ignored) {}
                }
            }
            run.setStatus("COMPLETED");
            run.setTotalQueries(recommendedEngines.size());
            run.setSuccessQueries(recommendedEngines.size());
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

    @Transactional
    public CrossBorderGenerateResponse generateLocalizedContent(CrossBorderGenerateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();

        Long articleId;
        try {
            articleId = Long.valueOf(request.articleId());
        } catch (NumberFormatException e) {
            throw new BizException("文章ID格式不正确");
        }

        ArticleEntity article = articleMapper.selectById(articleId);
        if (article == null || !tenantId.equals(article.getTenantId()) || article.getDeleted() != null && article.getDeleted() == 1) {
            throw new BizException("文章不存在");
        }

        List<Map<String, Object>> results = new ArrayList<>();
        for (Long localeId : request.localeIds()) {
            GeoLocaleEntity locale = localeMapper.selectById(localeId);
            if (locale == null || !tenantId.equals(locale.getTenantId())) {
                Map<String, Object> error = new LinkedHashMap<>();
                error.put("localeId", localeId);
                error.put("success", false);
                error.put("message", "目标市场不存在");
                results.add(error);
                continue;
            }

            String language = StringUtils.hasText(locale.getLanguage()) ? locale.getLanguage() : locale.getLocale();
            String region = StringUtils.hasText(locale.getRegion()) ? locale.getRegion() : "";

            String prompt = String.format("""
                    请将以下文章翻译并本地化为 %s（%s）市场，生成面向当地 AI 搜索和读者的 GEO 内容资产。

                    要求：
                    1. 使用 %s 语言输出标题、摘要、正文、FAQ 和 CTA。
                    2. 结合当地市场特点与搜索习惯，对关键词、案例、表达进行本地化适配。
                    3. 保留原文核心信息与结构，但不要逐字翻译；优先让内容符合本地读者阅读习惯。
                    4. 不得编造原文中没有的公司资质、客户案例或数据。

                    原文标题：%s
                    原文摘要：%s
                    原文正文：
                    %s
                    """,
                    language, region, language,
                    StringUtils.hasText(article.getTitle()) ? article.getTitle() : "",
                    StringUtils.hasText(article.getSummary()) ? article.getSummary() : "",
                    StringUtils.hasText(article.getContent()) ? article.getContent() : ""
            );

            List<String> keywords = new ArrayList<>();
            if (StringUtils.hasText(locale.getKeywordsJson())) {
                try {
                    List<String> parsed = objectMapper.readValue(locale.getKeywordsJson(), new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {});
                    if (parsed != null) keywords.addAll(parsed);
                } catch (Exception ignored) {
                }
            }

            ContentGenerationRequest generationRequest = new ContentGenerationRequest(
                    StringUtils.hasText(request.provider()) ? request.provider() : "deepseek",
                    "LOCALIZED_ARTICLE",
                    "ARTICLE",
                    null,
                    "ARTICLE",
                    String.valueOf(articleId),
                    null,
                    null,
                    String.format("%s_%s", language, region),
                    prompt,
                    keywords,
                    null,
                    false,
                    null,
                    Map.of("locale", locale.getLocale(), "language", language, "region", region),
                    "informational",
                    false,
                    region,
                    language
            );

            try {
                ContentGenerationResponse response = contentGenerationService.generate(generationRequest);
                Map<String, Object> ok = new LinkedHashMap<>();
                ok.put("localeId", localeId);
                ok.put("locale", locale.getLocale());
                ok.put("language", language);
                ok.put("region", region);
                ok.put("recordId", response.recordId());
                ok.put("title", response.title());
                ok.put("success", true);
                results.add(ok);
            } catch (Exception e) {
                Map<String, Object> error = new LinkedHashMap<>();
                error.put("localeId", localeId);
                error.put("locale", locale.getLocale());
                error.put("success", false);
                error.put("message", e.getMessage());
                results.add(error);
            }
        }

        long successCount = results.stream().filter(r -> Boolean.TRUE.equals(r.get("success"))).count();
        return new CrossBorderGenerateResponse(
                String.valueOf(articleId),
                (int) successCount,
                results
        );
    }
}
