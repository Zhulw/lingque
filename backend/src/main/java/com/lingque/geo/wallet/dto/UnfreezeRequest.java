package com.lingque.geo.wallet.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record UnfreezeRequest(
    @NotNull(message = "解冻金额不能为空")
    BigDecimal amount,
    String reason,
    String transactionId
) {}