package com.lingque.geo.subscription.payment.impl;

import com.lingque.geo.subscription.entity.RechargeOrderEntity;
import com.lingque.geo.subscription.payment.PaymentChannel;
import com.lingque.geo.subscription.payment.PaymentQueryResult;
import com.lingque.geo.subscription.payment.PaymentResult;
import java.util.Map;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 模拟支付渠道，仅用于本地开发和测试环境。
 */
@Component
@Order(0)
public class MockPaymentChannel implements PaymentChannel {

    public static final String CHANNEL = "MOCK";

    @Override
    public String channel() {
        return CHANNEL;
    }

    @Override
    public PaymentResult createPayment(RechargeOrderEntity order) {
        return new PaymentResult(
            CHANNEL,
            order.orderNo,
            order.amount,
            "MOCK",
            null,
            null,
            null,
            null
        );
    }

    @Override
    public boolean verifyNotify(Map<String, String> params) {
        return true;
    }

    @Override
    public String extractThirdTradeNo(Map<String, String> params) {
        return params.getOrDefault("thirdTradeNo", "MOCK_" + System.currentTimeMillis());
    }

    @Override
    public boolean isPaymentSuccessful(Map<String, String> params) {
        return true;
    }

    @Override
    public PaymentQueryResult query(String orderNo) {
        return new PaymentQueryResult(true, true, "MOCK_" + orderNo, null);
    }
}
