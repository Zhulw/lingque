package com.lingque.geo.referral.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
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

    /** AI 归因摘要订阅：开启后按频率（日报/周报）把归因报告发送到收件邮箱 */
    public record ReferralDigestSetting(
            boolean enabled,
            String frequency,
            String email
    ) {}

    public record ReferralDigestUpdateRequest(
            boolean enabled,
            String frequency,
            String email
    ) {}

    /** 站点验证结果：lastEventAt 非空表示已检测到接入事件 */
    public record SiteVerifyResponse(
            Long id,
            String domain,
            String status,
            boolean installed,
            OffsetDateTime lastEventAt,
            String lastEventType
    ) {}
    public record ReferralOverviewResponse(
            ReferralTotals totals,
            ReferralImpact impact,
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

    /**
     * AI 影响力洞察：AI 引用 vs 全站 的转化效率与金额贡献对比，
     * 直接回答"AI 流量带来的增量价值"。
     */
    public record ReferralImpact(
            BigDecimal aiConversionRate,
            BigDecimal allConversionRate,
            BigDecimal aiConversionValue,
            BigDecimal allConversionValue,
            BigDecimal aiAvgValuePerConversion,
            BigDecimal allAvgValuePerConversion,
            BigDecimal aiConversionShare
    ) {}

    public record ReferralPlatformItem(
            String code,
            String name,
            boolean ai,
            long sessions,
            long pageviews,
            long conversions,
            BigDecimal conversionValue,
            BigDecimal conversionRate,
            BigDecimal share
    ) {}

    public record ReferralTrendPoint(
            String date,
            long pageviews,
            long conversions,
            long sessions,
            BigDecimal conversionValue
    ) {}

    public record ReferralArticleItem(
            Long articleId,
            String title,
            long sessions,
            long pageviews,
            long conversions
    ) {}

    /** 归因报表响应：转化漏斗 + UTM 渠道归因 + 关键词归因 + 转化明细 */
    public record ReferralAttributionResponse(
            AttributionFunnel funnel,
            List<AttributionChannelItem> channels,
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

    /** UTM 渠道归因：按 utm_source 分组的会话/转化/转化金额（无 UTM 归为 direct） */
    public record AttributionChannelItem(
            String channel,
            long sessions,
            long conversions,
            BigDecimal conversionValue
    ) {}

    /** 关键词归因：用户在 AI 引擎中的提问(≈关键词) → 落地文章 → 会话/转化/金额/主要来源 */
    public record AttributionKeywordItem(
            String keyword,
            long aiSessions,
            long sessions,
            long pageviews,
            long conversions,
            BigDecimal conversionValue,
            String platformCode,
            String platformName,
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
