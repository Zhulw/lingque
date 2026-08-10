package com.lingque.geo.growth.service;

import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.RecommendationPower;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.RecommendationPowerComponent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * 计算“灵雀推荐力”。所有输入都是 0-100 的真实监测指标。
 */
@Component
public class RecommendationPowerCalculator {

    public static final String FORMULA_VERSION = "LRI-1.0";

    public RecommendationPower calculate(Input input) {
        if (input.sampleSize() <= 0) {
            return new RecommendationPower(
                    false,
                    BigDecimal.ZERO,
                    "not_available",
                    0,
                    FORMULA_VERSION,
                    List.of(),
                    "完成首次多模型 AI 可见度检测后，系统将基于真实回答计算推荐力。",
                    LocalDateTime.now()
            );
        }

        List<RecommendationPowerComponent> components = List.of(
                component("recommendation", "AI 推荐率", input.recommendationRate(), "0.30",
                        "品牌在 AI 回答中被明确推荐的比例"),
                component("mention", "品牌提及率", input.mentionRate(), "0.20",
                        "品牌在目标问题回答中出现的比例"),
                component("visibility", "答案可见度", input.visibilityScore(), "0.20",
                        "综合位置、篇幅和语义显著度的可见度得分"),
                component("owned_citation", "自有引用率", input.ownedCitationRate(), "0.15",
                        "AI 引用品牌官网或自有事实页面的比例"),
                component("evidence", "证据可信度", input.evidenceConfidence(), "0.15",
                        "综合任务成功率、证据完整度与跨模型一致性")
        );

        BigDecimal score = components.stream()
                .map(RecommendationPowerComponent::contribution)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(1, RoundingMode.HALF_UP);
        String level = score.compareTo(new BigDecimal("80")) >= 0 ? "leading"
                : score.compareTo(new BigDecimal("60")) >= 0 ? "growing"
                : score.compareTo(new BigDecimal("40")) >= 0 ? "emerging" : "starting";
        String summary = switch (level) {
            case "leading" -> "品牌已在目标 AI 答案中形成较稳定的推荐优势。";
            case "growing" -> "品牌已获得可见度，补强引用证据可以继续提升推荐率。";
            case "emerging" -> "品牌正在进入 AI 答案，建议优先攻克高价值问题与权威引用。";
            default -> "品牌的 AI 答案基础尚在建立，先完成事实库和基准监测。";
        };
        return new RecommendationPower(true, score, level, input.sampleSize(), FORMULA_VERSION,
                components, summary, LocalDateTime.now());
    }

    private RecommendationPowerComponent component(
            String key,
            String label,
            BigDecimal rawValue,
            String weightValue,
            String explanation
    ) {
        BigDecimal value = clamp(rawValue);
        BigDecimal weight = new BigDecimal(weightValue);
        BigDecimal contribution = value.multiply(weight).setScale(2, RoundingMode.HALF_UP);
        String status = value.compareTo(new BigDecimal("80")) >= 0 ? "strong"
                : value.compareTo(new BigDecimal("60")) >= 0 ? "healthy"
                : value.compareTo(new BigDecimal("40")) >= 0 ? "opportunity" : "priority";
        return new RecommendationPowerComponent(key, label, value, weight, contribution, status, explanation);
    }

    private BigDecimal clamp(BigDecimal value) {
        if (value == null) return BigDecimal.ZERO;
        return value.max(BigDecimal.ZERO).min(new BigDecimal("100")).setScale(2, RoundingMode.HALF_UP);
    }

    public record Input(
            long sampleSize,
            BigDecimal recommendationRate,
            BigDecimal mentionRate,
            BigDecimal visibilityScore,
            BigDecimal ownedCitationRate,
            BigDecimal evidenceConfidence
    ) {
    }
}
