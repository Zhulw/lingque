package com.lingque.geo.subscription.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record RechargeCreateRequest(
    @NotNull(message = "充值金额不能为空")
    BigDecimal amount,
    String channel
) {
}
