package com.lingque.geo.subscription.dto;

import com.lingque.geo.subscription.entity.TransactionRecordEntity;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record TransactionRecordResponse(
    Long id,
    Long tenantId,
    String type,
    String typeName,
    BigDecimal amount,
    BigDecimal balanceBefore,
    BigDecimal balanceAfter,
    String relatedOrderNo,
    String description,
    OffsetDateTime createdAt
) {
    public static TransactionRecordResponse from(TransactionRecordEntity entity) {
        return new TransactionRecordResponse(
            entity.id,
            entity.tenantId,
            entity.type,
            getTransactionTypeName(entity.type),
            entity.amount,
            entity.balanceBefore,
            entity.balanceAfter,
            entity.relatedOrderNo,
            entity.description,
            entity.createdAt
        );
    }

    private static String getTransactionTypeName(String type) {
        return switch (type) {
            case "RECHARGE" -> "充值";
            case "SUBSCRIPTION_PURCHASE" -> "套餐购买";
            case "SUBSCRIPTION_UPGRADE" -> "套餐升级";
            case "REFUND" -> "退款";
            case "MANUAL_ADJUST" -> "手动调整";
            default -> type;
        };
    }
}
