package com.lingque.geo.referral.dto;

import java.math.BigDecimal;
import java.util.List;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** AI Referral 相关数据传输对象 */
public final class ReferralDtos {

    private ReferralDtos() {}

    /** Beacon 埋点上报（公开接口，无需登录） */
    public record ReferralTrackRequest(
            @NotNull(message = "文章 ID 不能为空") @Positive(message = "文章 ID 必须为正数") Long articleId,
            @NotBlank(message = "会话 ID 不能为空") @Size(max = 80, message = "会话 ID 最长 80 个字符") String sessionId,
            @Size(max = 2048, message = "来源链接过长") String referer,
            @Size(max = 300, message = "页面路径过长") String pagePath,
            @Pattern(regexp = "pageview|conversion", message = "事件类型只能为 pageview 或 conversion") String eventType,
            @Size(max = 64, message = "事件名称过长") String eventName,
            @Size(max = 32, message = "来源标识过长") String source,
            @Size(max = 96, message = "事件 ID 过长") String eventId,
            @DecimalMin(value = "0.00", message = "转化金额不能为负数") @Digits(integer = 10, fraction = 2, message = "转化金额格式不正确") BigDecimal eventValue,
            @Pattern(regexp = "[A-Za-z]{3}", message = "币种必须为 3 位字母代码") String currency,
            @Size(max = 96, message = "订单号过长") String orderId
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
            BigDecimal conversionRate,
            BigDecimal conversionValue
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

    /** 归因报表响应：转化漏斗 + 关键词归因 + 转化明细 */
    public record ReferralAttributionResponse(
            AttributionFunnel funnel,
            List<AttributionKeywordItem> keywords,
            List<ConversionEventItem> conversions
    ) {}

    /** 转化漏斗：AI 来源 vs 全来源 的 会话→浏览→转化 链路 */
    public record AttributionFunnel(
            long aiSessions,
            long aiPageviews,
            long aiConversions,
            BigDecimal aiConversionRate,
            long allSessions,
            long allPageviews,
            long allConversions,
            BigDecimal allConversionRate
    ) {}

    /** 关键词归因：用户在 AI 引擎中的提问(≈关键词) → 落地文章 → 会话/转化 */
    public record AttributionKeywordItem(
            String keyword,
            long aiSessions,
            long sessions,
            long pageviews,
            long conversions,
            BigDecimal conversionRate
    ) {}

    /** 转化明细：单次转化事件 */
    public record ConversionEventItem(
            long id,
            String platformCode,
            String platformName,
            boolean ai,
            Long articleId,
            String articleTitle,
            String eventName,
            BigDecimal eventValue,
            String currency,
            String orderId,
            String entryPath,
            String occurredAt
    ) {}
}
