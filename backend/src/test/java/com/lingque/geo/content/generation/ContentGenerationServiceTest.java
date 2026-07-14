package com.lingque.geo.content.generation;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.article.mapper.ArticleMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.brand.dto.BrandProfileResponse;
import com.lingque.geo.brand.service.BrandProfileService;
import com.lingque.geo.content.generation.dto.ContentArticleDetailResponse;
import com.lingque.geo.content.generation.dto.ContentScoreCardResponse;
import com.lingque.geo.content.generation.mapper.AiGenerationRecordMapper;
import com.lingque.geo.content.generation.mapper.ContentQualityCheckMapper;
import com.lingque.geo.content.generation.mapper.ContentSourceSnapshotMapper;
import com.lingque.geo.content.generation.service.ContentGenerationService;
import com.lingque.geo.content.generation.template.ContentTemplateService;
import com.lingque.geo.knowledge.service.KnowledgeCitationService;
import com.lingque.geo.knowledge.service.KnowledgeContextService;
import com.lingque.geo.content.generation.service.ContentGenerationProgressService;
import com.lingque.geo.publishing.mapper.PublishingTaskMapper;
import com.lingque.geo.visibility.mapper.VisibilityResponseMapper;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

@ExtendWith(MockitoExtension.class)
class ContentGenerationServiceTest {

    private static final Long TENANT_ID = 1L;
    private static final Long USER_ID = 100L;
    private static final Long ARTICLE_ID = 42L;

    @Mock
    private AiGateway aiGateway;
    @Mock
    private AiGenerationRecordMapper generationRecordMapper;
    @Mock
    private ContentSourceSnapshotMapper sourceSnapshotMapper;
    @Mock
    private ContentQualityCheckMapper qualityCheckMapper;
    @Mock
    private VisibilityResponseMapper visibilityResponseMapper;
    @Mock
    private BrandProfileService brandProfileService;
    @Mock
    private KnowledgeContextService knowledgeContextService;
    @Mock
    private ArticleMapper articleMapper;
    @Mock
    private PublishingTaskMapper publishingTaskMapper;
    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private ContentTemplateService contentTemplateService;
    @Mock
    private KnowledgeCitationService knowledgeCitationService;
    @Mock
    private ContentGenerationProgressService progressService;

    private ObjectMapper objectMapper;
    private ContentGenerationService service;

    @BeforeEach
    void setUp() {
        UserContext.setTenantId(TENANT_ID);
        UserContext.setUserId(USER_ID);
        objectMapper = new ObjectMapper();
        service = new ContentGenerationService(
                aiGateway,
                generationRecordMapper,
                sourceSnapshotMapper,
                qualityCheckMapper,
                visibilityResponseMapper,
                brandProfileService,
                knowledgeContextService,
                articleMapper,
                publishingTaskMapper,
                jdbcTemplate,
                objectMapper,
                new TenantGuard(),
                contentTemplateService,
                knowledgeCitationService,
                progressService
        );
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void scoreCard_returnsDimensionsAndOverallScore() {
        String title = "Lingque 如何提升 AI 搜索品牌可见度";
        String content = "## 背景\nAI 搜索正在改变用户获取信息的方式。\n\n## FAQ\n问：什么是 GEO？\n答：生成引擎优化。";
        List<String> keywords = List.of("GEO", "AI搜索");

        stubArticle(title, content, keywords);
        when(brandProfileService.getCurrentTenantBrand()).thenReturn(brandProfile("Lingque"));

        ContentScoreCardResponse card = service.scoreCard(String.valueOf(ARTICLE_ID));

        assertNotNull(card);
        assertEquals(String.valueOf(ARTICLE_ID), card.articleId());
        assertBetween(card.brandConsistencyScore(), 0, 100);
        assertBetween(card.keywordCoverageScore(), 0, 100);
        assertBetween(card.structureScore(), 0, 100);
        assertBetween(card.geoRelevanceScore(), 0, 100);
        assertBetween(card.riskScore(), 0, 100);
        assertBetween(card.overallScore(), 0, 100);

        int expectedOverall = Math.round(
                (card.brandConsistencyScore()
                        + card.keywordCoverageScore()
                        + card.structureScore()
                        + card.geoRelevanceScore()
                        + card.riskScore()) / 5.0f
        );
        assertEquals(expectedOverall, card.overallScore());

        assertTrue(card.suggestions().size() >= 0);
        assertNotNull(card.details());
        assertEquals("Lingque", card.details().get("brandName"));
    }

    @Test
    void scoreCard_withoutBrandProfile_addsBrandSuggestion() {
        String title = "如何提升 AI 搜索品牌可见度";
        String content = "## 背景\n内容 without brand mention.";
        List<String> keywords = List.of("AI搜索");

        stubArticle(title, content, keywords);
        when(brandProfileService.getCurrentTenantBrand()).thenReturn(null);

        ContentScoreCardResponse card = service.scoreCard(String.valueOf(ARTICLE_ID));

        assertTrue(card.brandConsistencyScore() < 90);
        assertTrue(card.suggestions().stream().anyMatch(s -> s.contains("品牌档案")));
    }

    @Test
    void scoreCard_withAbsoluteExpression_penalizesRiskScore() {
        String title = "我们是行业第一";
        String content = "## 优势\n我们是唯一能够保证效果的平台。";
        List<String> keywords = List.of("第一");

        stubArticle(title, content, keywords);
        when(brandProfileService.getCurrentTenantBrand()).thenReturn(null);

        ContentScoreCardResponse card = service.scoreCard(String.valueOf(ARTICLE_ID));

        assertTrue(card.riskScore() < 90);
        assertTrue(card.issues().stream().anyMatch(i -> i.contains("绝对化")));
    }

    private void stubArticle(String title, String content, List<String> keywords) {
        ContentArticleDetailResponse article = new ContentArticleDetailResponse(
                String.valueOf(ARTICLE_ID),
                title,
                "摘要",
                content,
                "DRAFT",
                "AI_GENERATION",
                null,
                "not_submitted",
                "unpublished",
                "not_checked",
                BigDecimal.ZERO,
                "2024-01-01T00:00:00",
                "2024-01-01T00:00:00",
                List.of("GEO"),
                keywords,
                null
        );
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(ARTICLE_ID), eq(TENANT_ID)))
                .thenReturn(List.of(article));
    }

    private BrandProfileResponse brandProfile(String brandName) {
        return new BrandProfileResponse(
                1L, TENANT_ID, brandName, brandName,
                null, null, null, null, null, null, null, null,
                null, null, null, "ACTIVE", null, null
        );
    }

    private void assertBetween(Integer value, int min, int max) {
        assertNotNull(value);
        assertTrue(value >= min && value <= max,
                "Expected value between " + min + " and " + max + " but was " + value);
    }
}
