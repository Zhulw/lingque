package com.lingque.geo.wallet.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record TransferRequest(
    @NotNull(message = "转账金额不能为空")
    @DecimalMin(value = "0.01", message = "转账金额必须大于0")
    BigDecimal amount,
    @NotNull(message = "目标钱包ID不能为空")
    Long targetWalletId,
    String description
) {}