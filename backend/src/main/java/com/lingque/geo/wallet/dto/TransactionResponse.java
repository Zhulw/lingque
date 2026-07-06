package com.lingque.geo.wallet.dto;

import com.lingque.geo.wallet.entity.TransactionEntity;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record TransactionResponse(
    Long id,
    Long tenantId,
    Long walletId,
    String type,
    BigDecimal amount,
    BigDecimal balanceBefore,
    BigDecimal balanceAfter,
    String description,
    String relatedType,
    Long relatedId,
    String status,
    Long createdBy,
    OffsetDateTime createdAt
) {
    public static TransactionResponse from(TransactionEntity entity) {
        return new TransactionResponse(
            entity.id,
            entity.tenantId,
            entity.walletId,
            entity.type,
            entity.amount,
            entity.balanceBefore,
            entity.balanceAfter,
            entity.description,
            entity.relatedType,
            entity.relatedId,
            entity.status,
            entity.createdBy,
            entity.createdAt
        );
    }
}
