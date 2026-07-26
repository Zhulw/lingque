package com.lingque.geo.subscription.payment.impl;

import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.response.AlipayTradePagePayResponse;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.alipay.api.internal.util.AlipaySignature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.subscription.config.PaymentProperties;
import com.lingque.geo.subscription.entity.RechargeOrderEntity;
import com.lingque.geo.subscription.payment.PaymentChannel;
import com.lingque.geo.subscription.payment.PaymentQueryResult;
import com.lingque.geo.subscription.payment.PaymentResult;
import java.util.Map;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 支付宝电脑网站支付渠道。
 * 配置真实密钥后可直接使用；未配置时创建订单会提示缺少配置。
 */
@Component
@Order(1)
public class AlipayChannel implements PaymentChannel {

    public static final String CHANNEL = "ALIPAY";

    private final PaymentProperties paymentProperties;
    private final ObjectMapper objectMapper;

    public AlipayChannel(PaymentProperties paymentProperties, ObjectMapper objectMapper) {
        this.paymentProperties = paymentProperties;
        this.objectMapper = objectMapper;
    }

    @Override
    public String channel() {
        return CHANNEL;
    }

    @Override
    public PaymentResult createPayment(RechargeOrderEntity order) {
        PaymentProperties.Alipay alipay = paymentProperties.getAlipay();
        assertConfigured(alipay);

        AlipayClient client = buildClient(alipay);
        AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
        request.setReturnUrl(paymentProperties.getCallbackBaseUrl() + "/recharge/orders/" + order.orderNo + "/return");
        request.setNotifyUrl(paymentProperties.getCallbackBaseUrl() + "/recharge/orders/" + order.orderNo + "/notify");

        String body = String.format(
            "{\"out_trade_no\":\"%s\",\"total_amount\":\"%s\",\"subject\":\"账户充值\",\"product_code\":\"FAST_INSTANT_TRADE_PAY\",\"timeout_express\":\"30m\"}",
            order.orderNo,
            order.amount.toPlainString()
        );
        request.setBizContent(body);

        try {
            AlipayTradePagePayResponse response = client.pageExecute(request);
            if (!response.isSuccess()) {
                throw new BizException("支付宝下单失败: " + response.getMsg() + " " + response.getSubMsg());
            }
            return new PaymentResult(
                CHANNEL,
                order.orderNo,
                order.amount,
                "PAGE",
                response.getBody(),
                null,
                null,
                null
            );
        } catch (AlipayApiException e) {
            throw new BizException("支付宝下单异常: " + e.getMessage());
        }
    }

    @Override
    public boolean verifyNotify(Map<String, String> params) {
        PaymentProperties.Alipay alipay = paymentProperties.getAlipay();
        if (!alipay.isEnabled()) {
            return false;
        }
        try {
            boolean signatureValid = AlipaySignature.rsaCheckV1(
                params,
                alipay.getAlipayPublicKey(),
                alipay.getCharset(),
                alipay.getSignType()
            );
            return signatureValid && alipay.getAppId() != null
                && alipay.getAppId().equals(params.get("app_id"));
        } catch (AlipayApiException e) {
            return false;
        }
    }

    @Override
    public String extractThirdTradeNo(Map<String, String> params) {
        return params.get("trade_no");
    }

    @Override
    public boolean isPaymentSuccessful(Map<String, String> params) {
        String tradeStatus = params.get("trade_status");
        return "TRADE_SUCCESS".equals(tradeStatus) || "TRADE_FINISHED".equals(tradeStatus);
    }

    @Override
    public PaymentQueryResult query(String orderNo) {
        PaymentProperties.Alipay alipay = paymentProperties.getAlipay();
        if (!alipay.isEnabled()) {
            return new PaymentQueryResult(false, false, null, "支付宝未配置");
        }

        AlipayClient client = buildClient(alipay);
        AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
        request.setBizContent("{\"out_trade_no\":\"" + orderNo + "\"}");
        try {
            AlipayTradeQueryResponse response = client.execute(request);
            if (!response.isSuccess()) {
                return new PaymentQueryResult(false, false, null, response.getSubMsg());
            }
            boolean paid = "TRADE_SUCCESS".equals(response.getTradeStatus()) || "TRADE_FINISHED".equals(response.getTradeStatus());
            return new PaymentQueryResult(true, paid, response.getTradeNo(), null);
        } catch (AlipayApiException e) {
            return new PaymentQueryResult(false, false, null, e.getMessage());
        }
    }

    private AlipayClient buildClient(PaymentProperties.Alipay alipay) {
        return new DefaultAlipayClient(
            alipay.getGatewayUrl(),
            alipay.getAppId(),
            alipay.getPrivateKey(),
            alipay.getFormat(),
            alipay.getCharset(),
            alipay.getPublicKey(),
            alipay.getSignType()
        );
    }

    private void assertConfigured(PaymentProperties.Alipay alipay) {
        if (!alipay.isEnabled()
            || isBlank(alipay.getAppId())
            || isBlank(alipay.getPrivateKey())
            || isBlank(alipay.getPublicKey())
            || isBlank(alipay.getAlipayPublicKey())
            || isBlank(paymentProperties.getCallbackBaseUrl())) {
            throw new BizException("支付宝支付未配置，请先配置 lingque.payment.alipay.*");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
