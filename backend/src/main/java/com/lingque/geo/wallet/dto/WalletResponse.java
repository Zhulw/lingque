package com.lingque.geo.wallet.dto;

import com.lingque.geo.wallet.entity.WalletEntity;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record WalletResponse(
    Long id,
    Long tenantId,
    BigDecimal balance,
    BigDecimal frozenBalance,
    BigDecimal totalIncome,
    BigDecimal totalExpense,
    String currency,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
    public static WalletResponse from(WalletEntity entity) {
        return new WalletResponse(
            entity.id,
            entity.tenantId,
            entity.balance,
            entity.frozenBalance,
            entity.totalIncome,
            entity.totalExpense,
            entity.currency,
            entity.createdAt,
            entity.updatedAt
        );
    }
}
