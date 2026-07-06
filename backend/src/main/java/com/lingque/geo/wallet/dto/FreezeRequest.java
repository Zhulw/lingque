package com.lingque.geo.wallet.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record FreezeRequest(
    @NotNull(message = "冻结金额不能为空")
    @DecimalMin(value = "0.01", message = "冻结金额必须大于0")
    BigDecimal amount,
    String reason,
    String relatedType,
    Long relatedId
) {}