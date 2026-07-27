package com.lingque.geo.crawler.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.crawler.dto.CrawlReportDtos;
import com.lingque.geo.crawler.entity.CrawlerResultEntity;
import com.lingque.geo.crawler.entity.CrawlerTaskEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.lingque.geo.visibility.service.DeepSeekClient;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;

class CrawlReportAnalysisServiceTest {

    private CrawlerService crawlerService;
    private ObjectMapper objectMapper;
    private DeepSeekClient deepSeekClient;
    private CrawlReportAnalysisService analysisService;

    @BeforeEach
    void setUp() {
        crawlerService = Mockito.mock(CrawlerService.class);
        objectMapper = new ObjectMapper();
        deepSeekClient = Mockito.mock(DeepSeekClient.class);
        
        // Mock DeepSeekClient to throw an exception to test the fallback heuristic logic
        Mockito.when(deepSeekClient.chatWithSystemPrompt(Mockito.anyString(), Mockito.anyString(), Mockito.anyBoolean()))
            .thenThrow(new RuntimeException("Simulated LLM failure for testing heuristics"));
            
        analysisService = new CrawlReportAnalysisService(
            crawlerService,
            objectMapper,
            deepSeekClient,
            new TenantGuard()
        );
        UserContext.setTenantId(1L);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void testGenerateReportWithUnmatchedCategory_noNaN() {
        CrawlerTaskEntity task = new CrawlerTaskEntity();
        task.id = 100L;
        task.tenantId = 1L;
        task.brandName = "海底捞";
        task.brandDomain = "haidilao.com";
        task.questionsJson = "[\"测试未知问句列举\"]";
        task.providersJson = "[\"deepseek\"]";
        task.status = "COMPLETED";
        task.totalQueries = 1;
        task.indexedCount = 0;
        task.notIndexedCount = 1;
        task.coverageRate = BigDecimal.ZERO;
        task.createdAt = OffsetDateTime.now();

        CrawlerResultEntity result = new CrawlerResultEntity();
        result.id = 1L;
        result.taskId = 100L;
        result.tenantId = 1L;
        result.provider = "deepseek";
        result.question = "测试未知问句列举";
        result.answer = "暂无相关推荐和信息。";
        result.brandMentioned = false;
        result.mentionCount = 0;
        result.rankPosition = null;

        Mockito.when(crawlerService.findTaskById(eq(100L), anyLong())).thenReturn(task);
        Mockito.when(crawlerService.findResultsByTaskId(eq(100L), anyLong())).thenReturn(List.of(result));

        CrawlReportDtos.CrawlerReportSummary summary = analysisService.generateReport(100L);

        assertNotNull(summary);
        assertFalse(Double.isNaN(summary.geoScore()), "GEO score must not be NaN");
        assertTrue(summary.geoScore() >= 0);
        assertNotNull(summary.scoreBreakdown());
        assertFalse(Double.isNaN(summary.scoreBreakdown().categoryScore()), "Category score breakdown must not be NaN");
    }

    @Test
    void testGenerateReportWithResults_calculatesValidGeoScore() {
        CrawlerTaskEntity task = new CrawlerTaskEntity();
        task.id = 101L;
        task.tenantId = 1L;
        task.brandName = "海底捞";
        task.brandDomain = "haidilao.com";
        task.questionsJson = "[\"海底捞服务怎么样？\"]";
        task.providersJson = "[\"deepseek\"]";
        task.status = "COMPLETED";
        task.totalQueries = 1;
        task.indexedCount = 1;
        task.notIndexedCount = 0;
        task.coverageRate = BigDecimal.valueOf(100.0);
        task.createdAt = OffsetDateTime.now();

        CrawlerResultEntity result = new CrawlerResultEntity();
        result.id = 1L;
        result.taskId = 101L;
        result.tenantId = 1L;
        result.provider = "deepseek";
        result.question = "海底捞服务怎么样？";
        result.answer = "海底捞的服务非常好，值得强烈推荐！";
        result.brandMentioned = true;
        result.mentionCount = 2;
        result.rankPosition = 1;

        Mockito.when(crawlerService.findTaskById(eq(101L), anyLong())).thenReturn(task);
        Mockito.when(crawlerService.findResultsByTaskId(eq(101L), anyLong())).thenReturn(List.of(result));

        CrawlReportDtos.CrawlerReportSummary summary = analysisService.generateReport(101L);

        assertNotNull(summary);
        assertFalse(Double.isNaN(summary.geoScore()));
        assertTrue(summary.geoScore() > 0);
        assertNotNull(summary.scoreBreakdown());
        assertFalse(Double.isNaN(summary.scoreBreakdown().categoryScore()));
    }

    @Test
    void testCompetitorExtractionAcrossTenIndustries() {
        record IndustryCase(String industryName, String brandName, String answerText, List<String> expectedCompetitors) {}

        List<IndustryCase> testCases = List.of(
                new IndustryCase("新能源汽车", "蔚来", "推荐品牌：理想汽车公司、小鹏汽车公司、比亚迪股份、Tesla及极氪控股。", List.of("理想", "小鹏", "比亚迪", "特斯拉", "极氪")),
                new IndustryCase("餐饮火锅", "海底捞", "推荐品牌：巴奴毛肚火锅公司、呷哺呷哺集团、蜀大侠股份、楠火锅控股与凑凑火锅实业。", List.of("巴奴", "呷哺呷哺", "蜀大侠", "楠火锅", "凑凑")),
                new IndustryCase("动力电池", "宁德时代", "推荐品牌：亿纬锂能公司、国轩高科集团、欣旺达股份、中创新航控股与蜂巢能源实业。", List.of("亿纬锂能", "国轩高科", "欣旺达", "中创新航", "蜂巢能源")),
                new IndustryCase("企业软件", "用友", "推荐品牌：金蝶软件公司、纷享销客集团、销售易股份、SAP和Oracle。", List.of("金蝶", "纷享销客", "销售易", "SAP", "Oracle")),
                new IndustryCase("智能手机", "华为", "推荐品牌：苹果公司（Apple）、小米集团、OPPO、vivo、荣耀股份与三星实业。", List.of("苹果", "小米", "OPPO", "vivo", "荣耀", "三星")),
                new IndustryCase("美妆护肤", "珀莱雅", "推荐品牌：薇诺娜公司、花西子集团、完美日记股份、修丽可控股和欧莱雅实业。", List.of("薇诺娜", "花西子", "完美日记", "修丽可", "欧莱雅")),
                new IndustryCase("运动服饰", "安踏", "推荐品牌：李宁公司、特步集团、361度股份、Nike、Adidas与Lululemon。", List.of("李宁", "特步", "361度", "耐克", "阿迪达斯", "Lululemon")),
                new IndustryCase("智能家居", "美的", "推荐品牌：海尔公司、格力集团、海信股份、TCL、添可控股、追觅实业与石头科技。", List.of("海尔", "格力", "海信", "TCL", "添可", "追觅", "石头科技")),
                new IndustryCase("快递物流", "顺丰", "推荐品牌：京东物流公司、极兔速递集团、圆通速递股份、中通快递控股与菜鸟网络科技。", List.of("京东", "极兔", "圆通", "中通", "菜鸟")),
                new IndustryCase("生物医药", "恒瑞医药", "推荐品牌：百济神州公司、信达生物集团、药明康德股份、迈瑞医疗控股和复星医药实业。", List.of("百济神州", "信达生物", "药明康德", "迈瑞", "复星"))
        );

        for (int i = 0; i < testCases.size(); i++) {
            IndustryCase ic = testCases.get(i);
            Long taskId = 200L + i;

            CrawlerTaskEntity task = new CrawlerTaskEntity();
            task.id = taskId;
            task.tenantId = 1L;
            task.brandName = ic.brandName();
            task.brandDomain = "example.com";
            task.questionsJson = "[\"测试问句\"]";
            task.providersJson = "[\"deepseek\"]";
            task.status = "COMPLETED";
            task.totalQueries = 1;
            task.createdAt = OffsetDateTime.now();

            CrawlerResultEntity result = new CrawlerResultEntity();
            result.id = taskId * 10;
            result.taskId = taskId;
            result.tenantId = 1L;
            result.provider = "deepseek";
            result.question = ic.industryName() + "品牌对比";
            result.answer = ic.answerText();
            result.brandMentioned = true;
            result.mentionCount = 1;

            Mockito.when(crawlerService.findTaskById(eq(taskId), anyLong())).thenReturn(task);
            Mockito.when(crawlerService.findResultsByTaskId(eq(taskId), anyLong())).thenReturn(List.of(result));

            CrawlReportDtos.CrawlerReportSummary summary = analysisService.generateReport(taskId);

            assertNotNull(summary);
            assertNotNull(summary.competitorCounts(), "Competitor counts list should not be null for industry " + ic.industryName());
            assertFalse(summary.competitorCounts().isEmpty(), "Competitors should be extracted for industry " + ic.industryName());

            List<String> extractedNames = summary.competitorCounts().stream()
                    .map(CrawlReportDtos.CompetitorCount::competitorName)
                    .toList();

            System.out.println("[" + ic.industryName() + "] Brand: " + ic.brandName() + " -> Extracted Competitors: " + extractedNames);

            // 验证未误将目标品牌自身判定为竞品
            assertFalse(extractedNames.contains(ic.brandName()), "Target brand " + ic.brandName() + " must not appear in competitors!");
        }
    }
}
