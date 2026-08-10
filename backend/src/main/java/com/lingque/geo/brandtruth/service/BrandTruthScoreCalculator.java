package com.lingque.geo.brandtruth.service;

import com.lingque.geo.brandtruth.dto.BrandTruthDtos.ScoreComponent;
import com.lingque.geo.brandtruth.dto.BrandTruthDtos.Summary;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class BrandTruthScoreCalculator {

    public static final String PROTOCOL_VERSION = "BTP-1.0";

    public Summary calculate(Input input) {
        if (input.total() <= 0) {
            return new Summary(false, BigDecimal.ZERO, "not_available", 0, 0, 0, 0,
                    0, 0, 0, PROTOCOL_VERSION, List.of(),
                    "录入第一条品牌事实后，灵雀将开始计算品牌真相健康度。");
        }

        BigDecimal verification = ratio(input.verified(), input.total());
        BigDecimal evidence = ratio(input.evidenceBacked(), input.total());
        BigDecimal freshness = ratio(Math.max(0, input.total() - input.overdue()), input.total());
        BigDecimal consistency = ratio(Math.max(0, input.total() - input.conflicts()), input.total());
        List<ScoreComponent> components = List.of(
                component("verification", "审批覆盖", verification, "0.35", "已由企业责任人确认的品牌事实比例"),
                component("evidence", "证据覆盖", evidence, "0.30", "已关联官网、证照、案例或文件证据的事实比例"),
                component("freshness", "事实新鲜度", freshness, "0.20", "仍在复核有效期内的品牌事实比例"),
                component("consistency", "口径一致性", consistency, "0.15", "不存在同名冲突口径的品牌事实比例")
        );
        BigDecimal score = components.stream().map(ScoreComponent::contribution)
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(1, RoundingMode.HALF_UP);
        String level = score.compareTo(BigDecimal.valueOf(85)) >= 0 ? "trusted"
                : score.compareTo(BigDecimal.valueOf(65)) >= 0 ? "controlled"
                : score.compareTo(BigDecimal.valueOf(40)) >= 0 ? "developing" : "at_risk";
        String message = switch (level) {
            case "trusted" -> "品牌事实已形成稳定、可审计的企业级可信底座。";
            case "controlled" -> "主要品牌事实已受控，继续补齐证据和复核周期即可进入可信级。";
            case "developing" -> "品牌真相治理正在形成，应优先处理高风险与待审批事实。";
            default -> "当前事实口径存在较大治理缺口，不建议直接用于大规模 AI 内容交付。";
        };
        return new Summary(true, score, level, input.total(), input.verified(), input.pending(),
                input.overdue(), input.evidenceBacked(), input.criticalRisk(), input.conflicts(),
                PROTOCOL_VERSION, components, message);
    }

    private ScoreComponent component(String key, String label, BigDecimal value, String weightText, String explanation) {
        BigDecimal weight = new BigDecimal(weightText);
        return new ScoreComponent(key, label, value, weight,
                value.multiply(weight).setScale(2, RoundingMode.HALF_UP), explanation);
    }

    private BigDecimal ratio(long value, long total) {
        if (total <= 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(value).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP)
                .max(BigDecimal.ZERO).min(BigDecimal.valueOf(100));
    }

    public record Input(long total, long verified, long pending, long overdue,
                        long evidenceBacked, long criticalRisk, long conflicts) {
    }
}
