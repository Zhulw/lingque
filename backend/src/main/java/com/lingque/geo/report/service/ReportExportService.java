package com.lingque.geo.report.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.health.service.GeoHealthScoreService;
import com.lingque.geo.visibility.dto.VisibilityRunReportResponse;
import com.lingque.geo.visibility.service.VisibilityReportService;
import com.lingque.geo.visibility.service.VisibilityRunService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ReportExportService {

    private static final Logger log = LoggerFactory.getLogger(ReportExportService.class);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final TenantGuard tenantGuard;
    private final VisibilityReportService visibilityReportService;
    private final VisibilityRunService visibilityRunService;
    private final GeoHealthScoreService healthScoreService;

    private final Map<String, ShareLink> shareLinks = new ConcurrentHashMap<>();

    public ReportExportService(TenantGuard tenantGuard,
                               VisibilityReportService visibilityReportService,
                               VisibilityRunService visibilityRunService,
                               GeoHealthScoreService healthScoreService) {
        this.tenantGuard = tenantGuard;
        this.visibilityReportService = visibilityReportService;
        this.visibilityRunService = visibilityRunService;
        this.healthScoreService = healthScoreService;
    }

    public byte[] exportPdf(Long runId) {
        Long tenantId = tenantGuard.requireTenantId();
        VisibilityRunReportResponse report = visibilityReportService.getReport(runId);

        StringBuilder html = new StringBuilder();
        html.append("<html><head><style>");
        html.append("body { font-family: Arial, sans-serif; margin: 40px; }");
        html.append("h1 { color: #0f766e; border-bottom: 2px solid #0f766e; padding-bottom: 10px; }");
        html.append("h2 { color: #334155; margin-top: 30px; }");
        html.append(".table { border-collapse: collapse; width: 100%; margin-top: 15px; }");
        html.append(".table th, .table td { border: 1px solid #e2e8f0; padding: 10px; text-align: left; }");
        html.append(".table th { background: #f8fafc; font-weight: bold; }");
        html.append(".highlight { background: #fef3c7; }");
        html.append("</style></head><body>");

        html.append("<h1>AI 可见度检测报告</h1>");
        html.append("<p>品牌: ").append(report.overview().brandName()).append("</p>");
        html.append("<p>检测时间: ").append(formatDate(report.overview().createdAt())).append("</p>");

        html.append("<h2>检测概览</h2>");
        html.append("<table class='table'><tr><th>指标</th><th>数值</th></tr>");
        html.append("<tr><td>总任务数</td><td>").append(report.overview().totalJobs()).append("</td></tr>");
        html.append("<tr><td>完成任务数</td><td>").append(report.overview().completedJobs()).append("</td></tr>");
        html.append("<tr><td>品牌提及率</td><td>").append(report.overview().brandMentionRate()).append("%</td></tr>");
        html.append("<tr><td>推荐率</td><td>").append(report.overview().recommendRate()).append("%</td></tr>");
        html.append("<tr><td>可见度分数</td><td>").append(report.overview().visibilityScore()).append("</td></tr>");
        html.append("</table>");

        html.append("<h2>问题回答详情</h2>");
        html.append("<table class='table'><tr><th>问题</th><th>平台</th><th>提及品牌</th><th>推荐</th><th>排名</th></tr>");
        for (var item : report.responses()) {
            html.append("<tr><td>").append(escapeHtml(item.question())).append("</td>");
            html.append("<td>").append(item.provider()).append("</td>");
            html.append("<td>").append(item.brandMentioned() ? "是" : "否").append("</td>");
            html.append("<td>").append(item.recommended() ? "是" : "否").append("</td>");
            html.append("<td>").append(item.rankPosition() != null ? item.rankPosition() : "-").append("</td></tr>");
        }
        html.append("</table>");

        html.append("<h2>风险问题</h2>");
        if (report.riskQuestions().isEmpty()) {
            html.append("<p>无风险问题</p>");
        } else {
            html.append("<table class='table'><tr><th>问题</th><th>风险类型</th><th>说明</th></tr>");
            for (var item : report.riskQuestions()) {
                html.append("<tr><td>").append(escapeHtml(item.question())).append("</td>");
                html.append("<td>").append(item.riskType()).append("</td>");
                html.append("<td class='highlight'>").append(escapeHtml(item.reason())).append("</td></tr>");
            }
            html.append("</table>");
        }

        html.append("<h2>优化建议</h2>");
        html.append("<ul>");
        for (var item : report.recommendations()) {
            html.append("<li><strong>[").append(item.severity()).append("]</strong> ")
                    .append(item.title()).append(": ").append(escapeHtml(item.content())).append("</li>");
        }
        html.append("</ul>");

        html.append("</body></html>");

        return html.toString().getBytes();
    }

    public byte[] exportExcel(Long runId) throws IOException {
        Long tenantId = tenantGuard.requireTenantId();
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
        sheet.getRow(row - 1).createCell(1).setCellValue(report.overview().brandMentionRate() + "%");

        sheet.createRow(row++).createCell(0).setCellValue("推荐率");
        sheet.getRow(row - 1).createCell(1).setCellValue(report.overview().recommendRate() + "%");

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
        String token = UUID.randomUUID().toString();

        shareLinks.put(token, new ShareLink(runId, tenantId, System.currentTimeMillis()));

        return token;
    }

    public VisibilityRunReportResponse getSharedReport(String token) {
        ShareLink link = shareLinks.get(token);
        if (link == null) {
            throw new IllegalArgumentException("分享链接无效");
        }

        if (System.currentTimeMillis() - link.timestamp > 24 * 60 * 60 * 1000) {
            shareLinks.remove(token);
            throw new IllegalArgumentException("分享链接已过期");
        }

        return visibilityReportService.getReport(link.runId);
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

    private String formatDate(java.time.LocalDateTime dateTime) {
        if (dateTime == null) return "-";
        return dateTime.format(DATE_FORMATTER);
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private record ShareLink(Long runId, Long tenantId, long timestamp) {}
}