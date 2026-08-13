package com.lingque.geo.report.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CommandCenterResponse;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.ImpactProof;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.MetricDelta;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.RecommendationPower;
import com.lingque.geo.growth.service.GrowthIntelligenceService;
import com.lingque.geo.report.service.PdfReportRenderer.CustomerSuccessReportData;
import com.lingque.geo.report.service.PdfReportRenderer.MetricRow;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 客户成功中心周报/月报 PDF：复用 commandCenter 的核心指标与行动建议，
 * 通过 PdfReportRenderer 渲染为 PDF 字节流。
 */
@Service
public class CustomerSuccessReportService {

    private final GrowthIntelligenceService growthService;
    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;
    private final PdfReportRenderer pdfReportRenderer;

    public CustomerSuccessReportService(GrowthIntelligenceService growthService,
                                        JdbcTemplate jdbcTemplate,
                                        TenantGuard tenantGuard,
                                        PdfReportRenderer pdfReportRenderer) {
        this.growthService = growthService;
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
        this.pdfReportRenderer = pdfReportRenderer;
    }

    public byte[] exportCustomerSuccessPdf(String period) {
        boolean monthly = "monthly".equalsIgnoreCase(period);
        int days = monthly ? 30 : 7;
        Long tenantId = tenantGuard.requireTenantId();
        CommandCenterResponse center = growthService.commandCenter(days);

        String brandName = resolveBrandName(tenantId);
        LocalDateTime now = LocalDateTime.now();
        String dateRange = now.toLocalDate().minusDays(days - 1L) + " ~ " + now.toLocalDate();

        CustomerSuccessReportData data = new CustomerSuccessReportData(
                "灵雀 GEO · 客户成功" + (monthly ? "月报" : "周报"),
                brandName,
                dateRange,
                buildMetrics(center, tenantId, days),
                buildTrendSummary(center),
                buildActions(center)
        );
        try {
            return pdfReportRenderer.renderCustomerSuccess(data);
        } catch (IOException exception) {
            throw new IllegalStateException("客户成功报告生成失败", exception);
        }
    }

    private List<MetricRow> buildMetrics(CommandCenterResponse center, Long tenantId, int days) {
        List<MetricRow> metrics = new ArrayList<>();
        RecommendationPower power = center.recommendationPower();
        metrics.add(new MetricRow("灵雀推荐力",
                power.available() ? formatNumber(power.score()) + " 分（" + power.level() + "）" : "暂无真实样本"));
        metrics.add(new MetricRow("AI 可见度", formatNumber(center.impactProof().current().visibilityScore()) + " 分"));
        metrics.add(new MetricRow("品牌提及率", formatPercent(center.impactProof().current().mentionRate())));
        metrics.add(new MetricRow("AI 会话数", center.attribution().aiSessions() + " 次"));
        metrics.add(new MetricRow("客户转化", center.attribution().conversions() + " 次"));
        metrics.add(new MetricRow("转化金额", "¥" + formatNumber(center.attribution().revenue())));
        metrics.add(new MetricRow("上线完成度", center.onboarding().percent() + "%"));
        metrics.add(new MetricRow("近 " + days + " 天发布文章", publishedArticles(tenantId, days) + " 篇"));
        metrics.add(new MetricRow("待办行动建议", center.actions().size() + " 条"));
        return metrics;
    }

    private String buildTrendSummary(CommandCenterResponse center) {
        ImpactProof proof = center.impactProof();
        List<String> parts = new ArrayList<>();
        for (MetricDelta delta : proof.deltas()) {
            String sign = delta.delta().signum() > 0 ? "+" : "";
            parts.add(delta.label() + " " + sign + formatNumber(delta.delta()) + delta.unit());
        }
        StringBuilder summary = new StringBuilder("对比上一周期：");
        summary.append(String.join("、", parts)).append("。");
        if (proof.notes() != null && !proof.notes().isEmpty()) {
            summary.append(String.join("", proof.notes()));
        }
        return summary.toString();
    }

    private List<String> buildActions(CommandCenterResponse center) {
        return center.actions().stream().limit(3)
                .map(item -> "[" + priorityLabel(item.priority()) + "] " + item.title() + "：" + item.reason())
                .toList();
    }

    private String priorityLabel(String priority) {
        return switch (priority == null ? "" : priority) {
            case "high" -> "高";
            case "medium" -> "中";
            default -> "建议";
        };
    }

    private String resolveBrandName(Long tenantId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT COALESCE(
                    (SELECT brand_name FROM visibility_run
                      WHERE tenant_id = ? AND deleted = 0
                        AND status IN ('completed','partial_failed')
                      ORDER BY completed_at DESC LIMIT 1),
                    (SELECT name FROM tenant WHERE id = ?)) AS brand
                """, tenantId, tenantId);
        if (rows.isEmpty()) return "品牌";
        Object brand = rows.getFirst().get("brand");
        return brand == null || String.valueOf(brand).isBlank() ? "品牌" : String.valueOf(brand);
    }

    private long publishedArticles(Long tenantId, int days) {
        Timestamp since = Timestamp.valueOf(LocalDateTime.now().minusDays(days));
        Long count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM article_publish_record
                WHERE tenant_id = ? AND deleted = 0 AND publish_status IN ('published','success')
                  AND created_at >= ?
                """, Long.class, tenantId, since);
        return count == null ? 0 : count;
    }

    private String formatPercent(BigDecimal value) {
        return value == null ? "0%" : formatNumber(value) + "%";
    }

    private String formatNumber(BigDecimal value) {
        if (value == null) return "0";
        return value.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
