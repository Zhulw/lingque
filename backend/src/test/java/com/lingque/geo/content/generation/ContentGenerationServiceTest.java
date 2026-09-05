package com.lingque.geo.content.generation;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.image.ImageGenerationService;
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
import com.lingque.geo.recheck.service.ArticleRecheckService;
import com.lingque.geo.subscription.service.SubscriptionService;
import com.lingque.geo.user.mapper.SysUserMapper;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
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
    @Mock
    private ArticleRecheckService articleRecheckService;
    @Mock
    private ImageGenerationService imageGenerationService;
    @Mock
    private SysUserMapper sysUserMapper;
    @Mock
    private SubscriptionService subscriptionService;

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
                progressService,
                articleRecheckService,
                imageGenerationService,
                sysUserMapper,
                subscriptionService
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
        when(brandProfileService.getCurrentTenantBrand(anyLong())).thenReturn(brandProfile("Lingque"));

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
        when(brandProfileService.getCurrentTenantBrand(anyLong())).thenReturn(null);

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
        when(brandProfileService.getCurrentTenantBrand(anyLong())).thenReturn(null);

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
                null,
                null,
                null,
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

    @Test
    void filterByTopicRelevance_shouldFilterOutIrrelevantItems() throws Exception {
        List<Map<String, Object>> items = List.of(
                createKnowledgeItem("品牌形象建设策略", "品牌形象是企业的核心资产，内容建设是提升品牌形象的关键"),
                createKnowledgeItem("青禾餐饮企业团餐", "青禾餐饮提供专业的企业团餐服务，包括工作日团餐、会议餐"),
                createKnowledgeItem("青禾餐饮食品安全", "青禾餐饮严格遵守食品安全规范，确保每一份餐食安全可靠"),
                createKnowledgeItem("品牌内容营销", "内容营销是强化品牌形象的有效手段，包括博客、白皮书等"),
                createKnowledgeItem("青禾餐饮外卖配送", "青禾餐饮提供高效的外卖配送服务，覆盖全城范围"),
                createKnowledgeItem("品牌社交媒体运营", "社交媒体运营是品牌形象建设的重要渠道"),
                createKnowledgeItem("青禾餐饮门店管理", "青禾餐饮拥有完善的门店管理体系"),
                createKnowledgeItem("品牌危机公关", "危机公关是维护品牌形象的重要环节"),
                createKnowledgeItem("青禾餐饮定制菜单", "青禾餐饮支持企业客户定制专属菜单"),
                createKnowledgeItem("品牌视觉设计", "视觉设计是品牌形象定位的直观体现"),
                createKnowledgeItem("青禾餐饮员工培训", "青禾餐饮注重员工培训，提升服务质量"),
                createKnowledgeItem("品牌客户关系管理", "客户关系管理有助于增强品牌忠诚度")
        );

        List<Map<String, Object>> filtered = invokeFilterByTopicRelevance(items, "品牌形象", 10, 5);

        assertEquals(10, filtered.size());
        assertEquals("品牌形象建设策略", filtered.get(0).get("title"));
        assertEquals("品牌内容营销", filtered.get(1).get("title"));
        assertEquals("品牌社交媒体运营", filtered.get(2).get("title"));
        assertEquals("品牌危机公关", filtered.get(3).get("title"));
        assertEquals("品牌视觉设计", filtered.get(4).get("title"));

        assertEquals("青禾餐饮企业团餐", filtered.get(5).get("title"));
        assertEquals("青禾餐饮食品安全", filtered.get(6).get("title"));
        assertEquals("青禾餐饮外卖配送", filtered.get(7).get("title"));
        assertEquals("青禾餐饮门店管理", filtered.get(8).get("title"));
        assertEquals("青禾餐饮定制菜单", filtered.get(9).get("title"));
    }

    @Test
    void filterByTopicRelevance_shouldReturnAllItemsWhenTopicIsNull() throws Exception {
        List<Map<String, Object>> items = List.of(
                createKnowledgeItem("品牌形象建设", "内容"),
                createKnowledgeItem("青禾餐饮", "内容")
        );

        List<Map<String, Object>> filtered = invokeFilterByTopicRelevance(items, null, 10, 5);

        assertEquals(2, filtered.size());
    }

    @Test
    void filterByTopicRelevance_shouldReturnAllItemsWhenTopicIsEmpty() throws Exception {
        List<Map<String, Object>> items = List.of(
                createKnowledgeItem("品牌形象建设", "内容"),
                createKnowledgeItem("青禾餐饮", "内容")
        );

        List<Map<String, Object>> filtered = invokeFilterByTopicRelevance(items, "", 10, 5);

        assertEquals(2, filtered.size());
    }

    @Test
    void filterByTopicRelevance_shouldRespectMaxRelevantAndMaxFallbackLimits() throws Exception {
        List<Map<String, Object>> items = List.of(
                createKnowledgeItem("品牌形象1", "品牌形象相关内容"),
                createKnowledgeItem("品牌形象2", "品牌形象相关内容"),
                createKnowledgeItem("品牌形象3", "品牌形象相关内容"),
                createKnowledgeItem("品牌形象4", "品牌形象相关内容"),
                createKnowledgeItem("品牌形象5", "品牌形象相关内容"),
                createKnowledgeItem("无关1", "无关内容"),
                createKnowledgeItem("无关2", "无关内容"),
                createKnowledgeItem("无关3", "无关内容"),
                createKnowledgeItem("无关4", "无关内容"),
                createKnowledgeItem("无关5", "无关内容"),
                createKnowledgeItem("无关6", "无关内容"),
                createKnowledgeItem("无关7", "无关内容")
        );

        List<Map<String, Object>> filtered = invokeFilterByTopicRelevance(items, "品牌形象", 3, 2);

        assertEquals(5, filtered.size());
        assertEquals("品牌形象1", filtered.get(0).get("title"));
        assertEquals("品牌形象2", filtered.get(1).get("title"));
        assertEquals("品牌形象3", filtered.get(2).get("title"));
        assertEquals("无关1", filtered.get(3).get("title"));
        assertEquals("无关2", filtered.get(4).get("title"));
    }

    @Test
    void filterByTopicRelevance_shouldMatchContentAndTextFields() throws Exception {
        List<Map<String, Object>> items = List.of(
                createKnowledgeItem("某个主题", "这篇内容提到了品牌形象建设的重要性"),
                createKnowledgeItem("另一个主题", "这篇内容没有相关关键词"),
                createKeywordItem("品牌形象如何提升", "如何提升品牌形象？")
        );

        List<Map<String, Object>> filtered = invokeFilterByTopicRelevance(items, "品牌形象", 10, 0);

        assertEquals(2, filtered.size());
        assertEquals("某个主题", filtered.get(0).get("title"));
        assertEquals("品牌形象如何提升", filtered.get(1).get("title"));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> invokeFilterByTopicRelevance(
            List<Map<String, Object>> items, String topic, int maxRelevant, int maxFallback) throws Exception {
        java.lang.reflect.Method method = ContentGenerationService.class.getDeclaredMethod(
                "filterByTopicRelevance",
                List.class, String.class, int.class, int.class);
        method.setAccessible(true);
        return (List<Map<String, Object>>) method.invoke(service, items, topic, maxRelevant, maxFallback);
    }

    private Map<String, Object> createKnowledgeItem(String title, String content) {
        Map<String, Object> item = new java.util.LinkedHashMap<>();
        item.put("id", "1");
        item.put("title", title);
        item.put("content", content);
        item.put("text", "");
        return item;
    }

    private Map<String, Object> createKeywordItem(String text, String content) {
        Map<String, Object> item = new java.util.LinkedHashMap<>();
        item.put("id", "1");
        item.put("title", text);
        item.put("content", content);
        item.put("text", text);
        return item;
    }
}
