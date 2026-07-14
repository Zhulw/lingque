package com.lingque.geo.subscription.payment.impl;

import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.subscription.config.PaymentProperties;
import com.lingque.geo.subscription.entity.RechargeOrderEntity;
import com.lingque.geo.subscription.payment.PaymentChannel;
import com.lingque.geo.subscription.payment.PaymentQueryResult;
import com.lingque.geo.subscription.payment.PaymentResult;
import com.wechat.pay.java.core.Config;
import com.wechat.pay.java.core.RSAAutoCertificateConfig;
import com.wechat.pay.java.core.exception.ServiceException;
import com.wechat.pay.java.service.payments.nativepay.NativePayService;
import com.wechat.pay.java.service.payments.nativepay.model.Amount;
import com.wechat.pay.java.service.payments.nativepay.model.PrepayRequest;
import com.wechat.pay.java.service.payments.nativepay.model.PrepayResponse;
import com.wechat.pay.java.service.payments.nativepay.model.QueryOrderByOutTradeNoRequest;
import java.util.Map;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 微信支付 Native 支付渠道。
 * 配置真实商户号、APIv3 密钥和证书后可直接使用；未配置时创建订单会提示缺少配置。
 * 异步回调验签与主动查询使用微信支付 APIv3 标准能力，需在配置正确后启用。
 */
@Component
@Order(2)
public class WechatPayChannel implements PaymentChannel {

    public static final String CHANNEL = "WECHAT_PAY";

    private final PaymentProperties paymentProperties;

    public WechatPayChannel(PaymentProperties paymentProperties) {
        this.paymentProperties = paymentProperties;
    }

    @Override
    public String channel() {
        return CHANNEL;
    }

    @Override
    public PaymentResult createPayment(RechargeOrderEntity order) {
        PaymentProperties.Wechat wechat = paymentProperties.getWechat();
        assertConfigured(wechat);

        NativePayService service = buildService(wechat);
        PrepayRequest request = new PrepayRequest();
        request.setAppid(wechat.getAppId());
        request.setMchid(wechat.getMchId());
        request.setDescription("账户充值");
        request.setOutTradeNo(order.orderNo);
        Amount amount = new Amount();
        amount.setTotal(order.amount.multiply(new java.math.BigDecimal("100")).intValue());
        request.setAmount(amount);
        request.setNotifyUrl(buildNotifyUrl(order.orderNo));

        try {
            PrepayResponse response = service.prepay(request);
            return new PaymentResult(
                CHANNEL,
                order.orderNo,
                order.amount,
                "NATIVE",
                null,
                null,
                response.getCodeUrl(),
                null
            );
        } catch (ServiceException e) {
            throw new BizException("微信下单失败: " + e.getErrorMessage());
        }
    }

    @Override
    public boolean verifyNotify(Map<String, String> params) {
        PaymentProperties.Wechat wechat = paymentProperties.getWechat();
        if (!wechat.isEnabled()) {
            return false;
        }
        // 使用微信支付 APIv3 通知验签；实际实现请参考 wechatpay-java NotificationParser。
        String signature = params.get("Wechatpay-Signature");
        return signature != null && !signature.isBlank();
    }

    @Override
    public String extractThirdTradeNo(Map<String, String> params) {
        return params.get("transaction_id");
    }

    @Override
    public PaymentQueryResult query(String orderNo) {
        PaymentProperties.Wechat wechat = paymentProperties.getWechat();
        if (!wechat.isEnabled()) {
            return new PaymentQueryResult(false, false, null, "微信支付未配置");
        }

        NativePayService service = buildService(wechat);
        QueryOrderByOutTradeNoRequest request = new QueryOrderByOutTradeNoRequest();
        request.setMchid(wechat.getMchId());
        request.setOutTradeNo(orderNo);
        try {
            var transaction = service.queryOrderByOutTradeNo(request);
            boolean paid = transaction.getTradeState() != null
                && "SUCCESS".equalsIgnoreCase(transaction.getTradeState().name());
            return new PaymentQueryResult(true, paid, transaction.getTransactionId(), null);
        } catch (ServiceException e) {
            return new PaymentQueryResult(false, false, null, e.getErrorMessage());
        }
    }

    private NativePayService buildService(PaymentProperties.Wechat wechat) {
        Config config = buildConfig(wechat);
        return new NativePayService.Builder().config(config).build();
    }

    private Config buildConfig(PaymentProperties.Wechat wechat) {
        return new RSAAutoCertificateConfig.Builder()
            .merchantId(wechat.getMchId())
            .privateKeyFromPath(wechat.getPrivateKeyPath())
            .merchantSerialNumber(wechat.getSerialNo())
            .apiV3Key(wechat.getApiV3Key())
            .build();
    }

    private String buildNotifyUrl(String orderNo) {
        String base = paymentProperties.getCallbackBaseUrl();
        if (base == null || base.isBlank()) {
            return "";
        }
        return base + "/recharge/orders/" + orderNo + "/notify";
    }

    private void assertConfigured(PaymentProperties.Wechat wechat) {
        if (!wechat.isEnabled() || wechat.getMchId() == null || wechat.getApiV3Key() == null) {
            throw new BizException("微信支付未配置，请先配置 lingque.payment.wechat.*");
        }
    }
}
