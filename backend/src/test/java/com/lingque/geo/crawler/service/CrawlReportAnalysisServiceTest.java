package com.lingque.geo.crawler.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.crawler.dto.CrawlReportDtos;
import com.lingque.geo.crawler.entity.CrawlerResultEntity;
import com.lingque.geo.crawler.entity.CrawlerTaskEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;

class CrawlReportAnalysisServiceTest {

    private CrawlerService crawlerService;
    private ObjectMapper objectMapper;
    private CrawlReportAnalysisService analysisService;

    @BeforeEach
    void setUp() {
        crawlerService = Mockito.mock(CrawlerService.class);
        objectMapper = new ObjectMapper();
        analysisService = new CrawlReportAnalysisService(crawlerService, objectMapper);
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
                new IndustryCase("新能源汽车", "蔚来", "推荐品牌有：理想汽车、小鹏汽车、比亚迪、Tesla及极氪。", List.of("理想", "小鹏", "比亚迪", "特斯拉", "极氪")),
                new IndustryCase("餐饮火锅", "海底捞", "同类火锅品牌包含巴奴毛肚火锅、呷哺呷哺、蜀大侠、楠火锅与凑凑火锅。", List.of("巴奴", "呷哺呷哺", "蜀大侠", "楠火锅", "凑凑")),
                new IndustryCase("动力电池", "宁德时代", "核心供应商有亿纬锂能、国轩高科、欣旺达、中创新航与蜂巢能源。", List.of("亿纬锂能", "国轩高科", "欣旺达", "中创新航", "蜂巢能源")),
                new IndustryCase("企业软件", "用友", "ERP软件竞争对手主要为金蝶、纷享销客、销售易、SAP和Oracle。", List.of("金蝶", "纷享销客", "销售易", "SAP", "Oracle")),
                new IndustryCase("智能手机", "华为", "主流品牌有苹果（Apple）、小米、OPPO、vivo、荣耀与三星。", List.of("苹果", "小米", "OPPO", "vivo", "荣耀", "三星")),
                new IndustryCase("美妆护肤", "珀莱雅", "国货美妆品牌主要有薇诺娜、花西子、完美日记、修丽可和欧莱雅。", List.of("薇诺娜", "花西子", "完美日记", "修丽可", "欧莱雅")),
                new IndustryCase("运动服饰", "安踏", "运动鞋服同类品牌有李宁、特步、361度、Nike、Adidas与Lululemon。", List.of("李宁", "特步", "361度", "耐克", "阿迪达斯", "Lululemon")),
                new IndustryCase("智能家居", "美的", "家电品牌包含海尔、格力、海信、TCL、添可、追觅与石头科技。", List.of("海尔", "格力", "海信", "TCL", "添可", "追觅", "石头科技")),
                new IndustryCase("快递物流", "顺丰", "快递物流竞争对手主要为京东物流、极兔速递、圆通速递、中通快递与菜鸟网络。", List.of("京东", "极兔", "圆通", "中通", "菜鸟")),
                new IndustryCase("生物医药", "恒瑞医药", "同行有百济神州、信达生物、药明康德、迈瑞医疗和复星医药。", List.of("百济神州", "信达生物", "药明康德", "迈瑞", "复星"))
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
