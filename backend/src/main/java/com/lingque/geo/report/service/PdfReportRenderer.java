package com.lingque.geo.report.service;

import com.lingque.geo.visibility.dto.VisibilityRunReportResponse;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Component;

@Component
public class PdfReportRenderer {

    private static final int PAGE_WIDTH = 1190;
    private static final int PAGE_HEIGHT = 1684;
    private static final int MARGIN_X = 82;
    private static final int MARGIN_TOP = 82;
    private static final int MARGIN_BOTTOM = 92;
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 客户成功中心周报/月报的单行指标 */
    public record MetricRow(String label, String value) {
    }

    /** 客户成功中心周报/月报的可渲染数据 */
    public record CustomerSuccessReportData(
            String title,
            String brandName,
            String dateRange,
            List<MetricRow> metrics,
            String trendSummary,
            List<String> actions
    ) {
    }

    public byte[] renderCustomerSuccess(CustomerSuccessReportData report) throws IOException {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PageCanvas canvas = new PageCanvas(document);

            canvas.heading(safe(report.title()), 40);
            canvas.paragraph("品牌：" + safe(report.brandName()), 24, true);
            canvas.paragraph("统计周期：" + safe(report.dateRange()), 22, false);

            canvas.section("关键指标");
            if (report.metrics() == null || report.metrics().isEmpty()) {
                canvas.muted("暂无指标数据。");
            } else {
                for (MetricRow row : report.metrics()) {
                    canvas.metricRow(safe(row.label()), safe(row.value()));
                }
            }

            canvas.section("趋势简述");
            if (report.trendSummary() == null || report.trendSummary().isBlank()) {
                canvas.muted("暂无趋势数据。");
            } else {
                canvas.paragraph(report.trendSummary(), 22, false);
            }

            canvas.section("下一步行动建议");
            if (report.actions() == null || report.actions().isEmpty()) {
                canvas.muted("暂无行动建议。");
            } else {
                int index = 1;
                for (String action : report.actions()) {
                    canvas.item(index++ + ". " + safe(action), "");
                }
            }

            canvas.finish();
            document.save(output);
            return output.toByteArray();
        }
    }

    public byte[] render(VisibilityRunReportResponse report) throws IOException {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PageCanvas canvas = new PageCanvas(document);

            canvas.heading("AI 可见度检测报告", 42);
            canvas.paragraph("品牌：" + safe(report.overview().brandName()), 24, true);
            canvas.paragraph("检测任务：" + safe(report.overview().name()), 22, false);
            canvas.paragraph("检测时间：" + formatDate(report.overview().createdAt()), 22, false);

            canvas.section("检测概览");
            canvas.metric("总任务数", String.valueOf(report.overview().totalJobs()));
            canvas.metric("完成任务数", String.valueOf(report.overview().completedJobs()));
            canvas.metric("品牌提及率", formatPercent(report.overview().brandMentionRate()));
            canvas.metric("推荐率", formatPercent(report.overview().recommendRate()));
            canvas.metric("信源覆盖率", formatPercent(report.overview().sourceCoverageRate()));
            canvas.metric("可见度分数", safeNumber(report.overview().visibilityScore()));

            canvas.section("问题回答详情");
            if (report.responses().isEmpty()) {
                canvas.muted("本次检测没有成功回答。");
            } else {
                int index = 1;
                for (var item : report.responses()) {
                    canvas.item(
                            index++ + ". " + safe(item.question()),
                            "平台：" + safe(item.provider())
                                    + "　提及品牌：" + yesNo(item.brandMentioned())
                                    + "　推荐：" + yesNo(item.recommended())
                                    + "　排名：" + (item.rankPosition() == null ? "-" : item.rankPosition())
                    );
                }
            }

            canvas.section("风险问题");
            if (report.riskQuestions().isEmpty()) {
                canvas.muted("本次检测未发现风险问题。");
            } else {
                int index = 1;
                for (var item : report.riskQuestions()) {
                    canvas.item(
                            index++ + ". " + safe(item.question()),
                            "风险类型：" + safe(item.riskType()) + "　" + safe(item.reason())
                    );
                }
            }

            canvas.section("优化建议");
            if (report.recommendations().isEmpty()) {
                canvas.muted("暂无优化建议。");
            } else {
                int index = 1;
                for (var item : report.recommendations()) {
                    canvas.item(
                            index++ + ". [" + safe(item.severity()) + "] " + safe(item.title()),
                            safe(item.content())
                    );
                }
            }

            canvas.finish();
            document.save(output);
            return output.toByteArray();
        }
    }

    private String formatDate(java.time.LocalDateTime value) {
        return value == null ? "-" : value.format(DATE_FORMATTER);
    }

    private String formatPercent(BigDecimal ratio) {
        if (ratio == null) return "0%";
        return ratio.multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString() + "%";
    }

    private String safeNumber(BigDecimal value) {
        return value == null ? "0" : value.stripTrailingZeros().toPlainString();
    }

    private String yesNo(Boolean value) {
        return Boolean.TRUE.equals(value) ? "是" : "否";
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private static final class PageCanvas {

        private static final Color INK = new Color(30, 41, 59);
        private static final Color MUTED = new Color(100, 116, 139);
        private static final Color PRIMARY = new Color(79, 91, 255);
        private static final Color LINE = new Color(226, 232, 240);

        private final PDDocument document;
        private final FontFamily fonts = new FontFamily();
        private BufferedImage image;
        private Graphics2D graphics;
        private int y;
        private int pageNumber;

        private PageCanvas(PDDocument document) {
            this.document = document;
            newPage();
        }

        private void newPage() {
            image = new BufferedImage(PAGE_WIDTH, PAGE_HEIGHT, BufferedImage.TYPE_INT_RGB);
            graphics = image.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, PAGE_WIDTH, PAGE_HEIGHT);
            y = MARGIN_TOP;
            pageNumber++;
        }

        private void heading(String text, int size) throws IOException {
            ensureSpace(size + 42);
            graphics.setColor(PRIMARY);
            drawWrapped(text, fonts.bold(size), 1.35f);
            graphics.setColor(INK);
            y += 10;
        }

        private void section(String title) throws IOException {
            ensureSpace(90);
            y += 34;
            graphics.setColor(PRIMARY);
            graphics.fillRoundRect(MARGIN_X, y - 25, 8, 34, 8, 8);
            graphics.setColor(INK);
            drawWrapped(title, fonts.bold(29), 1.35f);
            graphics.setColor(LINE);
            graphics.fillRect(MARGIN_X, y + 5, PAGE_WIDTH - MARGIN_X * 2, 2);
            y += 24;
        }

        private void paragraph(String text, int size, boolean bold) throws IOException {
            ensureSpace(size + 18);
            graphics.setColor(INK);
            drawWrapped(text, bold ? fonts.bold(size) : fonts.regular(size), 1.5f);
            y += 6;
        }

        private void muted(String text) throws IOException {
            ensureSpace(58);
            graphics.setColor(MUTED);
            drawWrapped(text, fonts.regular(22), 1.55f);
            y += 10;
        }

        private void metric(String label, String value) throws IOException {
            ensureSpace(56);
            graphics.setColor(MUTED);
            graphics.setFont(fonts.regular(21));
            graphics.drawString(label, MARGIN_X, y);
            graphics.setColor(INK);
            graphics.setFont(fonts.bold(23));
            graphics.drawString(value, MARGIN_X + 330, y);
            y += 48;
        }

        private void metricRow(String label, String value) throws IOException {
            ensureSpace(48);
            graphics.setColor(LINE);
            graphics.fillRect(MARGIN_X, y - 40, PAGE_WIDTH - MARGIN_X * 2, 1);
            graphics.setColor(MUTED);
            graphics.setFont(fonts.regular(21));
            graphics.drawString(label, MARGIN_X, y);
            graphics.setColor(INK);
            graphics.setFont(fonts.bold(23));
            graphics.drawString(value, MARGIN_X + 420, y);
            y += 44;
        }

        private void item(String title, String detail) throws IOException {
            List<String> titleLines = wrap(title, fonts.bold(21));
            List<String> detailLines = wrap(detail, fonts.regular(20));
            int required = titleLines.size() * 31 + detailLines.size() * 30 + 32;
            ensureSpace(required);

            graphics.setColor(INK);
            drawLines(titleLines, fonts.bold(21), 31);
            graphics.setColor(MUTED);
            drawLines(detailLines, fonts.regular(20), 30);
            y += 18;
        }

        private void drawWrapped(String text, Font font, float lineHeight) {
            int height = Math.round(font.getSize2D() * lineHeight);
            drawLines(wrap(text, font), font, height);
        }

        private void drawLines(List<String> lines, Font font, int lineHeight) {
            graphics.setFont(font);
            for (String line : lines) {
                graphics.drawString(line, MARGIN_X, y);
                y += lineHeight;
            }
        }

        private List<String> wrap(String text, Font font) {
            String normalized = text == null ? "-" : text.replaceAll("\\s+", " ").trim();
            FontMetrics metrics = graphics.getFontMetrics(font);
            int maxWidth = PAGE_WIDTH - MARGIN_X * 2;
            List<String> lines = new ArrayList<>();
            StringBuilder current = new StringBuilder();

            for (int offset = 0; offset < normalized.length();) {
                int codePoint = normalized.codePointAt(offset);
                String character = new String(Character.toChars(codePoint));
                String candidate = current + character;
                if (!current.isEmpty() && metrics.stringWidth(candidate) > maxWidth) {
                    lines.add(current.toString());
                    current = new StringBuilder(character);
                } else {
                    current.append(character);
                }
                offset += Character.charCount(codePoint);
            }

            if (!current.isEmpty()) lines.add(current.toString());
            if (lines.isEmpty()) lines.add("-");
            return lines;
        }

        private void ensureSpace(int required) throws IOException {
            if (y + required <= PAGE_HEIGHT - MARGIN_BOTTOM) return;
            flushPage();
            newPage();
        }

        private void finish() throws IOException {
            flushPage();
        }

        private void flushPage() throws IOException {
            graphics.setColor(MUTED);
            graphics.setFont(fonts.regular(17));
            graphics.drawString("灵雀 GEO · 第 " + pageNumber + " 页", MARGIN_X, PAGE_HEIGHT - 45);
            graphics.dispose();

            try (ByteArrayOutputStream png = new ByteArrayOutputStream()) {
                ImageIO.write(image, "png", png);
                PDPage page = new PDPage(PDRectangle.A4);
                document.addPage(page);
                PDImageXObject pageImage =
                        PDImageXObject.createFromByteArray(document, png.toByteArray(), "report-page");
                try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                    stream.drawImage(
                            pageImage,
                            0,
                            0,
                            PDRectangle.A4.getWidth(),
                            PDRectangle.A4.getHeight()
                    );
                }
            }
        }
    }

    private static final class FontFamily {

        private static final String CJK_FONT = "Noto Sans CJK SC";

        private Font regular(int size) {
            return new Font(CJK_FONT, Font.PLAIN, size);
        }

        private Font bold(int size) {
            return new Font(CJK_FONT, Font.BOLD, size);
        }
    }
}
