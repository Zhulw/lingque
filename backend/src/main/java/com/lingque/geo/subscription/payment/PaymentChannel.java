package com.lingque.geo.subscription.payment;

import com.lingque.geo.subscription.entity.RechargeOrderEntity;
import java.util.Map;

/**
 * 支付渠道抽象。
 */
public interface PaymentChannel {

    /**
     * 渠道标识，如 ALIPAY / WECHAT_PAY / MOCK。
     */
    String channel();

    /**
     * 为充值订单创建支付参数（支付链接、表单、二维码地址等）。
     */
    PaymentResult createPayment(RechargeOrderEntity order);

    /**
     * 验证渠道异步回调签名，并解析第三方交易号。
     *
     * @param params 渠道回调参数
     * @return 验证通过返回 true；验证失败返回 false
     */
    boolean verifyNotify(Map<String, String> params);

    /**
     * 从渠道回调参数中提取第三方交易号。
     */
    String extractThirdTradeNo(Map<String, String> params);

    /**
     * 主动查询订单支付结果。
     */
    PaymentQueryResult query(String orderNo);
}
