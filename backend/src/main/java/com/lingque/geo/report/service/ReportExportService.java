package com.lingque.geo.report.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.health.service.GeoHealthScoreService;
import com.lingque.geo.report.entity.ReportShareLink;
import com.lingque.geo.report.mapper.ReportShareLinkMapper;
import com.lingque.geo.visibility.dto.VisibilityRunReportResponse;
import com.lingque.geo.visibility.service.VisibilityReportService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;

@Service
public class ReportExportService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int SHARE_TOKEN_BYTES = 32;
    private static final int SHARE_TTL_HOURS = 24;

    private final TenantGuard tenantGuard;
    private final VisibilityReportService visibilityReportService;
    private final GeoHealthScoreService healthScoreService;
    private final ReportShareLinkMapper shareLinkMapper;
    private final PdfReportRenderer pdfReportRenderer;

    public ReportExportService(TenantGuard tenantGuard,
                               VisibilityReportService visibilityReportService,
                               GeoHealthScoreService healthScoreService,
                               ReportShareLinkMapper shareLinkMapper,
                               PdfReportRenderer pdfReportRenderer) {
        this.tenantGuard = tenantGuard;
        this.visibilityReportService = visibilityReportService;
        this.healthScoreService = healthScoreService;
        this.shareLinkMapper = shareLinkMapper;
        this.pdfReportRenderer = pdfReportRenderer;
    }

    public byte[] exportPdf(Long runId) {
        VisibilityRunReportResponse report = visibilityReportService.getReport(runId);
        try {
            return pdfReportRenderer.render(report);
        } catch (IOException exception) {
            throw new IllegalStateException("PDF 报告生成失败", exception);
        }
    }

    public byte[] exportExcel(Long runId) throws IOException {
        VisibilityRunReportResponse report = visibilityReportService.getReport(runId);

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            Sheet overviewSheet = workbook.createSheet("检测概览");
            createOverviewSheet(workbook, overviewSheet, report);

            Sheet responseSheet = workbook.createSheet("回答详情");
            createResponseSheet(workbook, responseSheet, report);

            Sheet riskSheet = workbook.createSheet("风险问题");
            createRiskSheet(workbook, riskSheet, report);

            Sheet recommendationSheet = workbook.createSheet("优化建议");
            createRecommendationSheet(workbook, recommendationSheet, report);

            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    private void createOverviewSheet(Workbook workbook, Sheet sheet, VisibilityRunReportResponse report) {
        Row headerRow = sheet.createRow(0);
        createHeaderCell(workbook, headerRow, 0, "指标");
        createHeaderCell(workbook, headerRow, 1, "数值");

        int row = 1;
        sheet.createRow(row++).createCell(0).setCellValue("品牌名称");
        sheet.getRow(row - 1).createCell(1).setCellValue(report.overview().brandName());

        sheet.createRow(row++).createCell(0).setCellValue("检测名称");
        sheet.getRow(row - 1).createCell(1).setCellValue(report.overview().name());

        sheet.createRow(row++).createCell(0).setCellValue("总任务数");
        sheet.getRow(row - 1).createCell(1).setCellValue(report.overview().totalJobs());

        sheet.createRow(row++).createCell(0).setCellValue("完成任务数");
        sheet.getRow(row - 1).createCell(1).setCellValue(report.overview().completedJobs());

        sheet.createRow(row++).createCell(0).setCellValue("品牌提及率");
        sheet.getRow(row - 1).createCell(1).setCellValue(formatPercent(report.overview().brandMentionRate()));

        sheet.createRow(row++).createCell(0).setCellValue("推荐率");
        sheet.getRow(row - 1).createCell(1).setCellValue(formatPercent(report.overview().recommendRate()));

        sheet.createRow(row++).createCell(0).setCellValue("可见度分数");
        sheet.getRow(row - 1).createCell(1).setCellValue(report.overview().visibilityScore().doubleValue());

        sheet.autoSizeColumn(0);
        sheet.autoSizeColumn(1);
    }

    private void createResponseSheet(Workbook workbook, Sheet sheet, VisibilityRunReportResponse report) {
        Row headerRow = sheet.createRow(0);
        createHeaderCell(workbook, headerRow, 0, "问题");
        createHeaderCell(workbook, headerRow, 1, "平台");
        createHeaderCell(workbook, headerRow, 2, "模型");
        createHeaderCell(workbook, headerRow, 3, "提及品牌");
        createHeaderCell(workbook, headerRow, 4, "推荐");
        createHeaderCell(workbook, headerRow, 5, "排名");
        createHeaderCell(workbook, headerRow, 6, "可见度分数");

        int row = 1;
        for (var item : report.responses()) {
            sheet.createRow(row).createCell(0).setCellValue(item.question());
            sheet.getRow(row).createCell(1).setCellValue(item.provider());
            sheet.getRow(row).createCell(2).setCellValue(item.model());
            sheet.getRow(row).createCell(3).setCellValue(item.brandMentioned() ? "是" : "否");
            sheet.getRow(row).createCell(4).setCellValue(item.recommended() ? "是" : "否");
            sheet.getRow(row).createCell(5).setCellValue(item.rankPosition() != null ? item.rankPosition() : 0);
            sheet.getRow(row).createCell(6).setCellValue(item.visibilityScore() != null ? item.visibilityScore().doubleValue() : 0);
            row++;
        }

        for (int i = 0; i < 7; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private void createRiskSheet(Workbook workbook, Sheet sheet, VisibilityRunReportResponse report) {
        Row headerRow = sheet.createRow(0);
        createHeaderCell(workbook, headerRow, 0, "问题");
        createHeaderCell(workbook, headerRow, 1, "平台");
        createHeaderCell(workbook, headerRow, 2, "风险类型");
        createHeaderCell(workbook, headerRow, 3, "说明");

        int row = 1;
        for (var item : report.riskQuestions()) {
            sheet.createRow(row).createCell(0).setCellValue(item.question());
            sheet.getRow(row).createCell(1).setCellValue(item.provider());
            sheet.getRow(row).createCell(2).setCellValue(item.riskType());
            sheet.getRow(row).createCell(3).setCellValue(item.reason());
            row++;
        }

        for (int i = 0; i < 4; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private void createRecommendationSheet(Workbook workbook, Sheet sheet, VisibilityRunReportResponse report) {
        Row headerRow = sheet.createRow(0);
        createHeaderCell(workbook, headerRow, 0, "优先级");
        createHeaderCell(workbook, headerRow, 1, "标题");
        createHeaderCell(workbook, headerRow, 2, "说明");

        int row = 1;
        for (var item : report.recommendations()) {
            sheet.createRow(row).createCell(0).setCellValue(item.severity());
            sheet.getRow(row).createCell(1).setCellValue(item.title());
            sheet.getRow(row).createCell(2).setCellValue(item.content());
            row++;
        }

        for (int i = 0; i < 3; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private void createHeaderCell(Workbook workbook, Row row, int column, String value) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        cell.setCellStyle(style);
    }

    public String generateShareLink(Long runId) {
        Long tenantId = tenantGuard.requireTenantId();
        visibilityReportService.getReport(runId);

        byte[] tokenBytes = new byte[SHARE_TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        LocalDateTime now = LocalDateTime.now();

        ReportShareLink shareLink = new ReportShareLink();
        shareLink.setTenantId(tenantId);
        shareLink.setRunId(runId);
        shareLink.setTokenHash(hashToken(token));
        shareLink.setCreatedAt(now);
        shareLink.setExpiresAt(now.plusHours(SHARE_TTL_HOURS));
        shareLinkMapper.insert(shareLink);
        return token;
    }

    public VisibilityRunReportResponse getSharedReport(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("分享链接无效");
        }

        ReportShareLink link = shareLinkMapper.selectOne(
                new LambdaQueryWrapper<ReportShareLink>()
                        .eq(ReportShareLink::getTokenHash, hashToken(token))
                        .isNull(ReportShareLink::getRevokedAt)
                        .gt(ReportShareLink::getExpiresAt, LocalDateTime.now())
        );
        if (link == null) {
            throw new IllegalArgumentException("分享链接无效或已过期");
        }

        return visibilityReportService.getReportForTenant(link.getRunId(), link.getTenantId());
    }

    public Map<String, Object> getDashboardReport() {
        Long tenantId = tenantGuard.requireTenantId();

        var healthScore = healthScoreService.getLatestScore();
        var healthHistory = healthScoreService.getScoreHistory(7);

        return Map.of(
                "healthScore", healthScore,
                "healthHistory", healthHistory
        );
    }

    private String formatPercent(BigDecimal ratio) {
        if (ratio == null) {
            return "0%";
        }
        return ratio.multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString() + "%";
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }
}
