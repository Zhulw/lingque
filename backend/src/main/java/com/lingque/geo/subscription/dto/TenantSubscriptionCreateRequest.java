package com.lingque.geo.subscription.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record TenantSubscriptionCreateRequest(
    @NotNull(message = "套餐ID不能为空")
    Long planId,
    String status,
    OffsetDateTime startDate,
    OffsetDateTime endDate,
    Boolean autoRenew,
    String billingPeriod,
    BigDecimal totalAmount,
    BigDecimal paidAmount,
    String invoiceInfo,
    String remark
) {
}
