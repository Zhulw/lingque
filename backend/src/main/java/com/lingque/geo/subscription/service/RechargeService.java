package com.lingque.geo.subscription.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.subscription.config.PaymentProperties;
import com.lingque.geo.subscription.dto.RechargeCreateRequest;
import com.lingque.geo.subscription.dto.RechargeOrderResponse;
import com.lingque.geo.subscription.dto.TenantWalletResponse;
import com.lingque.geo.subscription.dto.TransactionRecordResponse;
import com.lingque.geo.subscription.entity.RechargeOrderEntity;
import com.lingque.geo.subscription.entity.TenantWalletEntity;
import com.lingque.geo.subscription.entity.TransactionRecordEntity;
import com.lingque.geo.subscription.mapper.RechargeOrderMapper;
import com.lingque.geo.subscription.mapper.TenantWalletMapper;
import com.lingque.geo.subscription.mapper.TransactionRecordMapper;
import com.lingque.geo.subscription.payment.PaymentChannel;
import com.lingque.geo.subscription.payment.PaymentChannelFactory;
import com.lingque.geo.subscription.payment.PaymentQueryResult;
import com.lingque.geo.subscription.payment.PaymentResult;
import com.lingque.geo.subscription.payment.impl.MockPaymentChannel;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class RechargeService {

    private static final Logger log = LoggerFactory.getLogger(RechargeService.class);

    private final TenantWalletMapper walletMapper;
    private final RechargeOrderMapper orderMapper;
    private final TransactionRecordMapper transactionMapper;
    private final TenantGuard tenantGuard;
    private final PaymentChannelFactory paymentChannelFactory;
    private final PaymentProperties paymentProperties;

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_PAYING = "PAYING";
    private static final String STATUS_SUCCESS = "SUCCESS";
    private static final String STATUS_FAILED = "FAILED";
    private static final String STATUS_CLOSED = "CLOSED";

    private static final BigDecimal MAX_RECHARGE_AMOUNT = new BigDecimal("100000");
    private static final Set<String> SUPPORTED_CHANNELS = Set.of("ALIPAY", "WECHAT_PAY", "MOCK");

    public RechargeService(TenantWalletMapper walletMapper,
                           RechargeOrderMapper orderMapper,
                           TransactionRecordMapper transactionMapper,
                           TenantGuard tenantGuard,
                           PaymentChannelFactory paymentChannelFactory,
                           PaymentProperties paymentProperties) {
        this.walletMapper = walletMapper;
        this.orderMapper = orderMapper;
        this.transactionMapper = transactionMapper;
        this.tenantGuard = tenantGuard;
        this.paymentChannelFactory = paymentChannelFactory;
        this.paymentProperties = paymentProperties;
    }

    public TenantWalletResponse getTenantWallet() {
        Long tenantId = tenantGuard.requireTenantId();
        TenantWalletEntity wallet = ensureWalletExists(tenantId);
        return TenantWalletResponse.from(wallet);
    }

    @Transactional
    public RechargeOrderResponse createRechargeOrder(RechargeCreateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();

        validateRechargeAmount(request.amount());

        String channel = StringUtils.hasText(request.channel()) ? request.channel().toUpperCase() : "ALIPAY";
        if (!SUPPORTED_CHANNELS.contains(channel)) {
            throw new BizException("不支持的支付渠道: " + channel);
        }
        if (MockPaymentChannel.CHANNEL.equals(channel) && !paymentProperties.isSimulateEnabled()) {
            throw new BizException("模拟支付已关闭");
        }

        // 本地/测试环境未配置真实渠道时，自动降级到 MOCK
        if (shouldUseMock(channel)) {
            channel = MockPaymentChannel.CHANNEL;
        }

        String orderNo = generateOrderNo();

        RechargeOrderEntity order = new RechargeOrderEntity();
        order.orderNo = orderNo;
        order.tenantId = tenantId;
        order.amount = request.amount();
        order.channel = channel;
        order.status = STATUS_PENDING;
        order.expireTime = OffsetDateTime.now().plusMinutes(30);
        orderMapper.insert(order);

        PaymentChannel paymentChannel = paymentChannelFactory.getChannel(channel);
        PaymentResult paymentResult = paymentChannel.createPayment(order);

        order.status = STATUS_PAYING;
        orderMapper.updateById(order);

        return RechargeOrderResponse.from(
            order,
            paymentResult.payType(),
            paymentResult.payForm(),
            paymentResult.payUrl(),
            paymentResult.qrCodeUrl(),
            paymentResult.prepayId()
        );
    }

    public RechargeOrderResponse getRechargeOrder(String orderNo) {
        Long tenantId = tenantGuard.requireTenantId();
        RechargeOrderEntity order = getOrderByOrderNo(orderNo);
        if (!order.tenantId.equals(tenantId)) {
            throw new BizException("充值订单不存在");
        }
        return RechargeOrderResponse.from(order);
    }

    public RechargeOrderResponse getPaymentParams(String orderNo) {
        Long tenantId = tenantGuard.requireTenantId();
        RechargeOrderEntity order = getOrderByOrderNo(orderNo);
        if (!order.tenantId.equals(tenantId)) {
            throw new BizException("充值订单不存在");
        }
        if (order.expireTime.isBefore(OffsetDateTime.now())) {
            throw new BizException("订单已过期");
        }
        if (!STATUS_PENDING.equals(order.status) && !STATUS_PAYING.equals(order.status)) {
            throw new BizException("订单状态不允许支付");
        }

        PaymentChannel paymentChannel = paymentChannelFactory.getChannel(order.channel);
        if (MockPaymentChannel.CHANNEL.equals(order.channel) && !paymentProperties.isSimulateEnabled()) {
            throw new BizException("模拟支付已关闭");
        }
        PaymentResult paymentResult = paymentChannel.createPayment(order);

        if (STATUS_PENDING.equals(order.status)) {
            order.status = STATUS_PAYING;
            orderMapper.updateById(order);
        }

        return RechargeOrderResponse.from(
            order,
            paymentResult.payType(),
            paymentResult.payForm(),
            paymentResult.payUrl(),
            paymentResult.qrCodeUrl(),
            paymentResult.prepayId()
        );
    }

    public PageResponse<RechargeOrderResponse> pageRechargeOrders(int pageNo, int pageSize, String status) {
        Long tenantId = tenantGuard.requireTenantId();
        LambdaQueryWrapper<RechargeOrderEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RechargeOrderEntity::getTenantId, tenantId);
        if (StringUtils.hasText(status)) {
            wrapper.eq(RechargeOrderEntity::getStatus, status);
        }
        wrapper.orderByDesc(RechargeOrderEntity::getCreatedAt);

        Page<RechargeOrderEntity> page = orderMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        List<RechargeOrderResponse> records = page.getRecords().stream()
            .map(RechargeOrderResponse::from)
            .collect(Collectors.toList());

        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), records);
    }

    @Transactional
    public void processPaymentCallback(String orderNo, Map<String, String> params) {
        RechargeOrderEntity order = getOrderByOrderNo(orderNo);
        if (MockPaymentChannel.CHANNEL.equals(order.channel)) {
            throw new BizException("模拟支付订单不接受匿名回调");
        }
        PaymentChannel paymentChannel = paymentChannelFactory.getChannel(order.channel);
        if (!paymentChannel.verifyNotify(params)) {
            throw new BizException("支付回调签名验证失败");
        }

        String notifiedOrderNo = paymentChannel.extractMerchantOrderNo(params);
        if (!order.orderNo.equals(notifiedOrderNo)) {
            throw new BizException("支付回调订单号不匹配");
        }
        if (!paymentChannel.isPaymentSuccessful(params)) {
            throw new BizException("支付回调状态不是成功");
        }
        BigDecimal paidAmount = paymentChannel.extractPaidAmount(params);
        if (paidAmount == null || order.amount.compareTo(paidAmount) != 0) {
            throw new BizException("支付回调金额不匹配");
        }

        String thirdTradeNo = paymentChannel.extractThirdTradeNo(params);
        if (!StringUtils.hasText(thirdTradeNo)) {
            throw new BizException("支付回调缺少第三方交易号");
        }

        if (STATUS_SUCCESS.equals(order.status)) {
            return;
        }
        if (!STATUS_PENDING.equals(order.status)
            && !STATUS_PAYING.equals(order.status)
            && !STATUS_CLOSED.equals(order.status)) {
            throw new BizException("订单状态不允许支付");
        }

        completeRechargeOrder(order, thirdTradeNo);
    }

    @Transactional
    public void simulatePayment(String orderNo) {
        if (!paymentProperties.isSimulateEnabled()) {
            throw new BizException("模拟支付已关闭");
        }
        Long tenantId = tenantGuard.requireTenantId();
        RechargeOrderEntity order = getOrderByOrderNo(orderNo);
        if (!tenantId.equals(order.tenantId)) {
            throw new BizException("充值订单不存在");
        }
        if (!MockPaymentChannel.CHANNEL.equals(order.channel)) {
            throw new BizException("仅模拟支付订单允许执行此操作");
        }
        if (STATUS_SUCCESS.equals(order.status)) {
            return;
        }
        if (!STATUS_PENDING.equals(order.status) && !STATUS_PAYING.equals(order.status)) {
            throw new BizException("订单状态不允许支付");
        }
        if (order.expireTime != null && order.expireTime.isBefore(OffsetDateTime.now())) {
            order.status = STATUS_CLOSED;
            orderMapper.updateById(order);
            throw new BizException("订单已过期");
        }
        completeRechargeOrder(order, "SIM_" + System.currentTimeMillis());
    }

    @Transactional
    public RechargeOrderResponse queryAndComplete(String orderNo) {
        Long tenantId = tenantGuard.requireTenantId();
        RechargeOrderEntity order = getOrderByOrderNo(orderNo);
        if (!order.tenantId.equals(tenantId)) {
            throw new BizException("充值订单不存在");
        }

        if (STATUS_SUCCESS.equals(order.status)) {
            return RechargeOrderResponse.from(order);
        }

        if (!STATUS_PENDING.equals(order.status) && !STATUS_PAYING.equals(order.status)) {
            return RechargeOrderResponse.from(order);
        }
        if (MockPaymentChannel.CHANNEL.equals(order.channel) && !paymentProperties.isSimulateEnabled()) {
            throw new BizException("模拟支付已关闭");
        }

        PaymentChannel paymentChannel = paymentChannelFactory.getChannel(order.channel);
        PaymentQueryResult queryResult = paymentChannel.query(orderNo);
        if (!queryResult.success()) {
            throw new BizException("查询支付结果失败: " + queryResult.errorMessage());
        }
        if (queryResult.paid()) {
            completeRechargeOrder(order, queryResult.thirdTradeNo());
        }

        return RechargeOrderResponse.from(order);
    }

    @Transactional
    public void closeExpiredOrders() {
        final int BATCH_SIZE = 100;
        int totalClosed = 0;
        List<RechargeOrderEntity> batch;
        do {
            batch = orderMapper.selectList(
                new LambdaQueryWrapper<RechargeOrderEntity>()
                    .in(RechargeOrderEntity::getStatus, STATUS_PENDING, STATUS_PAYING)
                    .lt(RechargeOrderEntity::getExpireTime, OffsetDateTime.now())
                    .last("LIMIT " + BATCH_SIZE)
            );
            for (RechargeOrderEntity order : batch) {
                order.status = STATUS_CLOSED;
                orderMapper.updateById(order);
            }
            totalClosed += batch.size();
        } while (batch.size() == BATCH_SIZE);
        if (totalClosed > 0) {
            log.info("关闭 {} 个过期充值订单", totalClosed);
        }
    }

    public PageResponse<TransactionRecordResponse> pageTransactions(int pageNo, int pageSize, String type) {
        Long tenantId = tenantGuard.requireTenantId();
        LambdaQueryWrapper<TransactionRecordEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TransactionRecordEntity::getTenantId, tenantId);
        if (StringUtils.hasText(type)) {
            wrapper.eq(TransactionRecordEntity::getType, type);
        }
        wrapper.orderByDesc(TransactionRecordEntity::getCreatedAt);

        Page<TransactionRecordEntity> page = transactionMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        List<TransactionRecordResponse> records = page.getRecords().stream()
            .map(TransactionRecordResponse::from)
            .collect(Collectors.toList());

        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), records);
    }

    @Transactional
    public void deductBalance(Long tenantId, BigDecimal amount, String orderNo, String description) {
        if (tenantId == null || amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("扣款参数无效");
        }
        ensureWalletExists(tenantId);

        int affected = walletMapper.atomicDeduct(tenantId, amount);
        if (affected == 0) {
            throw new BizException("余额不足");
        }

        TenantWalletEntity wallet = ensureWalletExists(tenantId);
        recordTransaction(tenantId, "SUBSCRIPTION_PURCHASE", amount.negate(),
            wallet.balance.add(amount), wallet.balance, orderNo, description);
    }

    /**
     * Completes a recharge by (1) crediting the wallet and (2) marking the order SUCCESS.
     * Order is marked LAST so that a successful credit is never rolled back by a subsequent
     * order-status failure — the transaction record provides idempotency if this method
     * is retried after a partial failure.
     */
    private void completeRechargeOrder(RechargeOrderEntity order, String thirdTradeNo) {
        if (STATUS_SUCCESS.equals(order.status)) {
            return;
        }

        OffsetDateTime payTime = OffsetDateTime.now();

        // Step 1: credit the wallet (idempotent via transactionExists check)
        creditWallet(order.tenantId, order.amount, order.orderNo);

        // Step 2: mark order SUCCESS — if this fails the whole transaction rolls back
        // but the wallet credit is safe because creditWallet is idempotent (checked above).
        int affected = orderMapper.atomicMarkSuccess(order.orderNo, payTime, thirdTradeNo);
        if (affected == 0) {
            // Already processed by another thread; wallet credit above was idempotent, safe to return.
            return;
        }

        // Update the in-memory object for the caller's convenience.
        order.status = STATUS_SUCCESS;
        order.payTime = payTime;
        order.thirdTradeNo = thirdTradeNo;
    }

    @Transactional
    public void creditWallet(Long tenantId, BigDecimal amount, String orderNo) {
        if (tenantId == null || amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("入账参数无效");
        }
        ensureWalletExists(tenantId);

        // 幂等：同一订单号只入账一次
        if (transactionExists(orderNo, "RECHARGE")) {
            return;
        }

        int affected = walletMapper.atomicCredit(tenantId, amount);
        if (affected == 0) {
            throw new BizException("充值入账失败");
        }

        TenantWalletEntity wallet = ensureWalletExists(tenantId);
        recordTransaction(tenantId, "RECHARGE", amount, wallet.balance.subtract(amount), wallet.balance, orderNo, "充值入账");
    }

    /**
     * 退款入账。退款只增加余额，不计入 totalIncome，避免与充值收入混淆。
     */
    @Transactional
    public void refundWallet(Long tenantId, BigDecimal amount, String orderNo, String description) {
        if (tenantId == null || amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("退款参数无效");
        }
        ensureWalletExists(tenantId);

        // 幂等：同一订单号只退款一次
        if (transactionExists(orderNo, "REFUND")) {
            return;
        }

        int affected = walletMapper.atomicRefund(tenantId, amount);
        if (affected == 0) {
            throw new BizException("退款入账失败");
        }

        TenantWalletEntity wallet = ensureWalletExists(tenantId);
        recordTransaction(tenantId, "REFUND", amount, wallet.balance.subtract(amount), wallet.balance, orderNo, description);
    }

    private TenantWalletEntity ensureWalletExists(Long tenantId) {
        TenantWalletEntity wallet = walletMapper.selectOne(
            new LambdaQueryWrapper<TenantWalletEntity>()
                .eq(TenantWalletEntity::getTenantId, tenantId)
        );

        if (wallet == null) {
            wallet = new TenantWalletEntity();
            wallet.tenantId = tenantId;
            wallet.balance = BigDecimal.ZERO;
            wallet.frozenBalance = BigDecimal.ZERO;
            wallet.totalIncome = BigDecimal.ZERO;
            wallet.totalExpense = BigDecimal.ZERO;
            wallet.currency = "CNY";
            walletMapper.insert(wallet);
        }

        return wallet;
    }

    private boolean transactionExists(String orderNo, String type) {
        if (!StringUtils.hasText(orderNo)) {
            return false;
        }
        Long count = transactionMapper.selectCount(
            new LambdaQueryWrapper<TransactionRecordEntity>()
                .eq(TransactionRecordEntity::getRelatedOrderNo, orderNo)
                .eq(TransactionRecordEntity::getType, type)
        );
        return count != null && count > 0;
    }

    private void recordTransaction(Long tenantId, String type, BigDecimal amount,
                                   BigDecimal balanceBefore, BigDecimal balanceAfter,
                                   String orderNo, String description) {
        TransactionRecordEntity record = new TransactionRecordEntity();
        record.tenantId = tenantId;
        record.type = type;
        record.amount = amount;
        record.balanceBefore = balanceBefore;
        record.balanceAfter = balanceAfter;
        record.relatedOrderNo = orderNo;
        record.description = description;
        transactionMapper.insert(record);
    }

    private RechargeOrderEntity getOrderByOrderNo(String orderNo) {
        RechargeOrderEntity order = orderMapper.selectOne(
            new LambdaQueryWrapper<RechargeOrderEntity>()
                .eq(RechargeOrderEntity::getOrderNo, orderNo)
        );
        if (order == null) {
            throw new BizException("充值订单不存在");
        }
        return order;
    }

    private void validateRechargeAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(new BigDecimal("0.01")) < 0) {
            throw new BizException("充值金额必须大于等于 0.01");
        }
        if (amount.compareTo(MAX_RECHARGE_AMOUNT) > 0) {
            throw new BizException("单笔充值金额不能超过 " + MAX_RECHARGE_AMOUNT);
        }
    }

    private boolean shouldUseMock(String channel) {
        if (MockPaymentChannel.CHANNEL.equals(channel)) {
            return true;
        }
        PaymentProperties.Alipay alipay = paymentProperties.getAlipay();
        PaymentProperties.Wechat wechat = paymentProperties.getWechat();
        if ("ALIPAY".equals(channel) && (!alipay.isEnabled() || alipay.getAppId() == null)) {
            return paymentProperties.isSimulateEnabled();
        }
        if ("WECHAT_PAY".equals(channel) && (!wechat.isEnabled() || wechat.getMchId() == null)) {
            return paymentProperties.isSimulateEnabled();
        }
        return false;
    }

    private String generateOrderNo() {
        return "RC" + System.currentTimeMillis() + String.format("%04d", (int) (Math.random() * 10000));
    }
}
