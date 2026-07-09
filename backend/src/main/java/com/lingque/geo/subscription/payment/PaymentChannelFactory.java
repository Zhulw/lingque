package com.lingque.geo.subscription.payment;

import com.lingque.geo.common.exception.BizException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class PaymentChannelFactory {

    private final Map<String, PaymentChannel> channelMap;

    public PaymentChannelFactory(List<PaymentChannel> channels) {
        this.channelMap = channels.stream()
            .collect(Collectors.toMap(PaymentChannel::channel, c -> c));
    }

    public PaymentChannel getChannel(String channel) {
        PaymentChannel paymentChannel = channelMap.get(channel);
        if (paymentChannel == null) {
            throw new BizException("不支持的支付渠道: " + channel);
        }
        return paymentChannel;
    }
}
