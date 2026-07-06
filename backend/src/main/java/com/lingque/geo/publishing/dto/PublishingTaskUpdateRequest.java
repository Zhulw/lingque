package com.lingque.geo.publishing.dto;

import java.math.BigDecimal;

public record PublishingTaskUpdateRequest(
    String status,
    String title,
    String content,
    BigDecimal price,
    String publishUrl,
    String errorMessage,
    String supplierOrderId
) {
}
