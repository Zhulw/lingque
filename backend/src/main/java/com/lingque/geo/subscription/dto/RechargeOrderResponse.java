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
    OffsetDateTime createdAt,
    String payType,
    String payForm,
    String payUrl,
    String qrCodeUrl,
    String prepayId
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
            entity.createdAt,
            null,
            null,
            null,
            null,
            null
        );
    }

    public static RechargeOrderResponse from(RechargeOrderEntity entity,
                                             String payType,
                                             String payForm,
                                             String payUrl,
                                             String qrCodeUrl,
                                             String prepayId) {
        return new RechargeOrderResponse(
            entity.id,
            entity.orderNo,
            entity.tenantId,
            entity.amount,
            entity.channel,
            entity.status,
            entity.expireTime,
            entity.payTime,
            entity.createdAt,
            payType,
            payForm,
            payUrl,
            qrCodeUrl,
            prepayId
        );
    }
}
