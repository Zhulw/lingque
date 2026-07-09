package com.lingque.geo.subscription.dto;

import com.lingque.geo.subscription.entity.TenantWalletEntity;
import java.math.BigDecimal;

public record TenantWalletResponse(
    Long id,
    Long tenantId,
    BigDecimal balance,
    BigDecimal frozenBalance
) {
    public static TenantWalletResponse from(TenantWalletEntity entity) {
        return new TenantWalletResponse(
            entity.id,
            entity.tenantId,
            entity.balance,
            entity.frozenBalance
        );
    }
}
