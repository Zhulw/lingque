package com.lingque.geo.report.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lingque.geo.visibility.dto.VisibilityRunReportResponse;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class PdfReportRendererTest {

    @Test
    void rendersARealPdfDocument() throws Exception {
        var overview = new VisibilityRunReportResponse.RunOverview(
                1L,
                "首次诊断",
                "测试品牌",
                "软件服务",
                "cn",
                "completed",
                2,
                2,
                0,
                new BigDecimal("0.50"),
                new BigDecimal("0.25"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("0.50"),
                BigDecimal.ONE,
                new BigDecimal("68.5"),
                null,
                LocalDateTime.now(),
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        var response = new VisibilityRunReportResponse(
                overview,
                List.of(),
                List.of(),
                List.of(),
                new VisibilityRunReportResponse.CitationAnalysis(
                        0, 0, 0, BigDecimal.ZERO, 0, BigDecimal.ZERO,
                        List.of(), List.of(), List.of()),
                List.of(),
                List.of(new VisibilityRunReportResponse.RecommendationItem(
                        "content",
                        "high",
                        "补充企业案例",
                        "围绕核心问题补充可验证的客户案例。"
                )),
                List.of(),
                List.of()
        );

        byte[] pdf = new PdfReportRenderer().render(response);

        assertTrue(pdf.length > 1_000);
        assertArrayEquals(
                "%PDF-".getBytes(StandardCharsets.US_ASCII),
                java.util.Arrays.copyOf(pdf, 5)
        );
    }
}
