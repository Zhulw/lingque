package com.lingque.geo.subscription.payment;

import java.math.BigDecimal;

/**
 * 支付渠道创建的支付参数结果。
 */
public record PaymentResult(
    String channel,
    String orderNo,
    BigDecimal amount,
    String payType,
    String payForm,
    String payUrl,
    String qrCodeUrl,
    String prepayId
) {
}
