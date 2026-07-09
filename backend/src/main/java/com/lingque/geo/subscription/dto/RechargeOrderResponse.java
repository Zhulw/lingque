package com.lingque.geo.subscription.dto;

import com.lingque.geo.subscription.entity.RechargeOrderEntity;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record RechargeOrderResponse(
    Long id,
    String orderNo,
    Long tenantId,
    BigDecimal amount,
    String channel,
    String status,
    OffsetDateTime expireTime,
    OffsetDateTime payTime,
    OffsetDateTime createdAt
) {
    public static RechargeOrderResponse from(RechargeOrderEntity entity) {
        return new RechargeOrderResponse(
            entity.id,
            entity.orderNo,
            entity.tenantId,
            entity.amount,
            entity.channel,
            entity.status,
            entity.expireTime,
            entity.payTime,
            entity.createdAt
        );
    }
}
