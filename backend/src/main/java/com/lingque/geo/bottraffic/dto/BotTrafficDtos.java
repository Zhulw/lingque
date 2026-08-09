package com.lingque.geo.bottraffic.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/** Bot/CDN 流量识别与转化归因 DTO */
public final class BotTrafficDtos {

    private BotTrafficDtos() {
    }

    /** 公开埋点：站点 JS / CDN 日志推送的页面访问 */
    public record BeaconRequest(
            String url,
            String path,
            String referer,
            String eventType,
            Integer statusCode
    ) {
    }

    /** 登记的站点页面 */
    public record PageItem(
            Long id,
            String title,
            String url,
            String urlPath,
            Boolean isConversion,
            Boolean isActive,
            Long visitCount,
            Long conversionCount,
            OffsetDateTime createdAt
    ) {
    }

    public record PageUpsertRequest(
            String title,
            String url,
            Boolean isConversion,
            Boolean isActive
    ) {
    }

    /** Bot 识别结果 */
    public record BotInfo(
            String name,
            String category,
            String label
    ) {
    }

    public record OverviewResponse(
            Totals totals,
            List<BotItem> bots,
            List<TrendPoint> trend,
            List<PageStatItem> pages,
            List<CategoryItem> categories
    ) {
    }

    public record Totals(
            long totalVisits,
            long aiBotVisits,
            long conversions,
            BigDecimal conversionRate
    ) {
    }

    public record BotItem(
            String name,
            String label,
            String category,
            boolean ai,
            long visits,
            long conversions,
            BigDecimal conversionRate,
            BigDecimal share
    ) {
    }

    public record CategoryItem(
            String category,
            String label,
            long visits
    ) {
    }

    public record TrendPoint(
            String day,
            long visits,
            long conversions
    ) {
    }

    public record PageStatItem(
            Long pageId,
            String title,
            String url,
            long visits,
            long conversions
    ) {
    }
}
