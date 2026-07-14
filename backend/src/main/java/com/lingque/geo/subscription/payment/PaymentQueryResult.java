package com.lingque.geo.subscription.payment;

/**
 * 支付渠道订单查询结果。
 */
public record PaymentQueryResult(
    boolean success,
    boolean paid,
    String thirdTradeNo,
    String errorMessage
) {
}
