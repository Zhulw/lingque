package com.lingque.geo.publishing.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record PublishingTaskCreateRequest(
    Long articleId,
    Long mediaOutletId,
    String title,
    String content,
    BigDecimal price
) {
}
