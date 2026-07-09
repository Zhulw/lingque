package com.lingque.geo.subscription.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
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
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class RechargeService {

    private final TenantWalletMapper walletMapper;
    private final RechargeOrderMapper orderMapper;
    private final TransactionRecordMapper transactionMapper;
    private final TenantGuard tenantGuard;

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_PAYING = "PAYING";
    private static final String STATUS_SUCCESS = "SUCCESS";
    private static final String STATUS_FAILED = "FAILED";
    private static final String STATUS_CLOSED = "CLOSED";

    public RechargeService(TenantWalletMapper walletMapper,
                           RechargeOrderMapper orderMapper,
                           TransactionRecordMapper transactionMapper,
                           TenantGuard tenantGuard) {
        this.walletMapper = walletMapper;
        this.orderMapper = orderMapper;
        this.transactionMapper = transactionMapper;
        this.tenantGuard = tenantGuard;
    }

    public TenantWalletResponse getTenantWallet() {
        Long tenantId = tenantGuard.requireTenantId();
        TenantWalletEntity wallet = ensureWalletExists(tenantId);
        return TenantWalletResponse.from(wallet);
    }

    @Transactional
    public RechargeOrderResponse createRechargeOrder(RechargeCreateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();

        if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("充值金额必须大于0");
        }

        String channel = StringUtils.hasText(request.channel()) ? request.channel() : "ALIPAY";

        String orderNo = generateOrderNo();

        RechargeOrderEntity order = new RechargeOrderEntity();
        order.orderNo = orderNo;
        order.tenantId = tenantId;
        order.amount = request.amount();
        order.channel = channel;
        order.status = STATUS_PENDING;
        order.expireTime = OffsetDateTime.now().plusMinutes(30);
        orderMapper.insert(order);

        return RechargeOrderResponse.from(order);
    }

    public RechargeOrderResponse getRechargeOrder(String orderNo) {
        Long tenantId = tenantGuard.requireTenantId();
        RechargeOrderEntity order = orderMapper.selectOne(
            new LambdaQueryWrapper<RechargeOrderEntity>()
                .eq(RechargeOrderEntity::getOrderNo, orderNo)
                .eq(RechargeOrderEntity::getTenantId, tenantId)
        );
        if (order == null) {
            throw new BizException("充值订单不存在");
        }
        return RechargeOrderResponse.from(order);
    }

    public Page<RechargeOrderResponse> pageRechargeOrders(int pageNo, int pageSize, String status) {
        Long tenantId = tenantGuard.requireTenantId();
        LambdaQueryWrapper<RechargeOrderEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RechargeOrderEntity::getTenantId, tenantId);
        if (StringUtils.hasText(status)) {
            wrapper.eq(RechargeOrderEntity::getStatus, status);
        }
        wrapper.orderByDesc(RechargeOrderEntity::getCreatedAt);

        Page<RechargeOrderEntity> page = orderMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        Page<RechargeOrderResponse> result = new Page<>();
        result.setCurrent(page.getCurrent());
        result.setSize(page.getSize());
        result.setTotal(page.getTotal());
        result.setRecords(page.getRecords().stream()
            .map(RechargeOrderResponse::from)
            .collect(Collectors.toList()));

        return result;
    }

    @Transactional
    public void processPaymentCallback(String orderNo, String thirdTradeNo) {
        RechargeOrderEntity order = orderMapper.selectOne(
            new LambdaQueryWrapper<RechargeOrderEntity>()
                .eq(RechargeOrderEntity::getOrderNo, orderNo)
        );

        if (order == null) {
            throw new BizException("充值订单不存在");
        }

        if (STATUS_SUCCESS.equals(order.status)) {
            return;
        }

        if (!STATUS_PENDING.equals(order.status) && !STATUS_PAYING.equals(order.status)) {
            throw new BizException("订单状态不允许支付");
        }

        if (order.expireTime.isBefore(OffsetDateTime.now())) {
            order.status = STATUS_CLOSED;
            orderMapper.updateById(order);
            throw new BizException("订单已过期");
        }

        order.status = STATUS_SUCCESS;
        order.payTime = OffsetDateTime.now();
        order.thirdTradeNo = thirdTradeNo;
        orderMapper.updateById(order);

        creditWallet(order.tenantId, order.amount, order.orderNo);
    }

    @Transactional
    public void simulatePayment(String orderNo) {
        processPaymentCallback(orderNo, "SIM_" + System.currentTimeMillis());
    }

    @Transactional
    public void closeExpiredOrders() {
        LambdaQueryWrapper<RechargeOrderEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RechargeOrderEntity::getStatus, STATUS_PENDING);
        wrapper.lt(RechargeOrderEntity::getExpireTime, OffsetDateTime.now());

        List<RechargeOrderEntity> expiredOrders = orderMapper.selectList(wrapper);
        for (RechargeOrderEntity order : expiredOrders) {
            order.status = STATUS_CLOSED;
            orderMapper.updateById(order);
        }
    }

    public Page<TransactionRecordResponse> pageTransactions(int pageNo, int pageSize, String type) {
        Long tenantId = tenantGuard.requireTenantId();
        LambdaQueryWrapper<TransactionRecordEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TransactionRecordEntity::getTenantId, tenantId);
        if (StringUtils.hasText(type)) {
            wrapper.eq(TransactionRecordEntity::getType, type);
        }
        wrapper.orderByDesc(TransactionRecordEntity::getCreatedAt);

        Page<TransactionRecordEntity> page = transactionMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        Page<TransactionRecordResponse> result = new Page<>();
        result.setCurrent(page.getCurrent());
        result.setSize(page.getSize());
        result.setTotal(page.getTotal());
        result.setRecords(page.getRecords().stream()
            .map(TransactionRecordResponse::from)
            .collect(Collectors.toList()));

        return result;
    }

    @Transactional
    public void deductBalance(Long tenantId, BigDecimal amount, String orderNo, String description) {
        TenantWalletEntity wallet = ensureWalletExists(tenantId);

        if (wallet.balance.compareTo(amount) < 0) {
            throw new BizException("余额不足");
        }

        BigDecimal balanceBefore = wallet.balance;
        wallet.balance = wallet.balance.subtract(amount);
        wallet.updatedAt = OffsetDateTime.now();
        walletMapper.updateById(wallet);

        recordTransaction(tenantId, "SUBSCRIPTION_PURCHASE", amount.negate(),
            balanceBefore, wallet.balance, orderNo, description);
    }

    private void creditWallet(Long tenantId, BigDecimal amount, String orderNo) {
        TenantWalletEntity wallet = ensureWalletExists(tenantId);

        BigDecimal balanceBefore = wallet.balance;
        wallet.balance = wallet.balance.add(amount);
        wallet.updatedAt = OffsetDateTime.now();
        walletMapper.updateById(wallet);

        recordTransaction(tenantId, "RECHARGE", amount, balanceBefore, wallet.balance, orderNo, "充值入账");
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
            walletMapper.insert(wallet);
        }

        return wallet;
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

    private String generateOrderNo() {
        return "RC" + System.currentTimeMillis() + String.format("%04d", (int) (Math.random() * 10000));
    }
}
