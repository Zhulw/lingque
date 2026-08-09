package com.lingque.geo.report.dto;

import java.math.BigDecimal;
import java.util.List;

/** 报告洞察相关数据传输对象（品牌情绪 / 每周摘要） */
public final class ReportInsightDtos {

    private ReportInsightDtos() {}

    /** 品牌情绪总览：分布 + 明细 */
    public record SentimentOverviewResponse(
            Long runId,
            long total,
            long positive,
            long neutral,
            long negative,
            BigDecimal positiveRate,
            BigDecimal negativeRate,
            boolean analyzed,
            List<SentimentItem> items
    ) {}

    public record SentimentItem(
            Long answerId,
            String provider,
            String question,
            String sentiment,
            Integer score,
            String excerpt
    ) {}

    /** 每周摘要邮件预览：用于「发送前预览」与邮件内容构建 */
    public record DigestPreviewResponse(
            String brandName,
            String period,
            String visibilityScore,
            String scoreChange,
            long mentionCount,
            long recommendCount,
            long newRecommendations,
            long publishedArticles,
            long referralConversions,
            long warningCount,
            String quotaStatus,
            String highlights
    ) {}
}
