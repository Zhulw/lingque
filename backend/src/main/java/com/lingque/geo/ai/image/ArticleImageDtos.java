package com.lingque.geo.ai.image;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class ArticleImageDtos {
    private ArticleImageDtos() {}

    public record PlanRequest(
            String title,
            @NotBlank String content,
            String summary,
            @Min(1) @Max(6) Integer count,
            String platform,
            String style,
            Long brandTemplateId
    ) {}

    public record GenerateRequest(
            @NotBlank String prompt,
            String negativePrompt,
            String altText,
            String insertAfter,
            String useType,
            String platform,
            String style,
            String size,
            Long brandTemplateId,
            Long sourceTaskId
    ) {}

    public record ImageTask(
            String id,
            String articleId,
            String status,
            String useType,
            String platform,
            String style,
            String size,
            String prompt,
            String negativePrompt,
            String altText,
            String insertAfter,
            String imageUrl,
            String aiDisclosure,
            BigDecimal estimatedCost,
            Long durationMs,
            String errorMessage,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        public String markdown() {
            return imageUrl == null ? null : "![" + (altText == null ? "AI配图" : altText) + "](" + imageUrl + ")";
        }
    }

    public record ImagePlan(List<ImageTask> items, int recommendedCount, String platform, String style) {}

    public record TemplateRequest(
            @NotBlank String name,
            @NotBlank String stylePrompt,
            String negativePrompt,
            String primaryColor,
            String platform
    ) {}

    public record BrandTemplate(
            String id,
            String name,
            String stylePrompt,
            String negativePrompt,
            String primaryColor,
            String platform,
            OffsetDateTime createdAt
    ) {}

    public record ImageStats(long total, long succeeded, long failed, long usedCount, BigDecimal estimatedCost, String costCurrency) {}
}
