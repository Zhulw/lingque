package com.lingque.geo.referral.dto;

import java.math.BigDecimal;
import java.util.List;

/** AI Referral 相关数据传输对象 */
public final class ReferralDtos {

    private ReferralDtos() {}

    /** Beacon 埋点上报（公开接口，无需登录） */
    public record ReferralTrackRequest(
            Long articleId,
            String sessionId,
            String referer,
            String pagePath,
            String eventType,
            String eventName,
            String source
    ) {}

    /** 总览响应：总量 + 平台分布 + 按日趋势 + 落地页 TOP */
    public record ReferralOverviewResponse(
            ReferralTotals totals,
            List<ReferralPlatformItem> platforms,
            List<ReferralTrendPoint> trend,
            List<ReferralArticleItem> topArticles
    ) {}

    public record ReferralTotals(
            long sessions,
            long aiSessions,
            long pageviews,
            long conversions,
            BigDecimal conversionRate
    ) {}

    public record ReferralPlatformItem(
            String code,
            String name,
            boolean ai,
            long sessions,
            long pageviews,
            long conversions,
            BigDecimal conversionRate,
            BigDecimal share
    ) {}

    public record ReferralTrendPoint(
            String date,
            long pageviews,
            long conversions,
            long sessions
    ) {}

    public record ReferralArticleItem(
            Long articleId,
            String title,
            long sessions,
            long pageviews,
            long conversions
    ) {}
}
