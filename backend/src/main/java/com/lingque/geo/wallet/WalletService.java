package com.lingque.geo.wallet;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.subscription.entity.TenantWalletEntity;
import com.lingque.geo.subscription.entity.TransactionRecordEntity;
import com.lingque.geo.subscription.mapper.TenantWalletMapper;
import com.lingque.geo.subscription.mapper.TransactionRecordMapper;
import com.lingque.geo.wallet.dto.*;
import com.lingque.geo.wallet.entity.WalletEntity;
import com.lingque.geo.wallet.mapper.WalletMapper;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 旧钱包模块已桥接到新的 tenant_wallet / transaction_record 体系。
 * 查询类接口直接读取新表，充值/提现/转账/冻结等资金操作请使用 /recharge 套餐充值体系。
 */
@Service
public class WalletService extends ServiceImpl<WalletMapper, WalletEntity> {

    private final TenantWalletMapper tenantWalletMapper;
    private final TransactionRecordMapper transactionRecordMapper;
    private final TenantGuard tenantGuard;

    public WalletService(TenantWalletMapper tenantWalletMapper,
                         TransactionRecordMapper transactionRecordMapper,
                         TenantGuard tenantGuard) {
        this.tenantWalletMapper = tenantWalletMapper;
        this.transactionRecordMapper = transactionRecordMapper;
        this.tenantGuard = tenantGuard;
    }

    public WalletResponse getWallet() {
        TenantWalletEntity wallet = getOrCreateTenantWalletEntity();
        return new WalletResponse(
            wallet.id,
            wallet.tenantId,
            wallet.balance,
            wallet.frozenBalance,
            wallet.totalIncome,
            wallet.totalExpense,
            wallet.currency,
            wallet.createdAt,
            wallet.updatedAt
        );
    }

    public PageResponse<TransactionResponse> getTransactionPage(long pageNo, long pageSize, String type, String status) {
        Long tenantId = tenantGuard.requireTenantId();

        LambdaQueryWrapper<TransactionRecordEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TransactionRecordEntity::getTenantId, tenantId);

        if (StringUtils.hasText(type)) {
            wrapper.eq(TransactionRecordEntity::getType, type.trim());
        }

        wrapper.orderByDesc(TransactionRecordEntity::getCreatedAt);

        Page<TransactionRecordEntity> resultPage = new Page<>(pageNo, pageSize);
        transactionRecordMapper.selectPage(resultPage, wrapper);

        List<TransactionResponse> records = resultPage.getRecords()
            .stream()
            .map(this::toTransactionResponse)
            .toList();

        return PageResponse.of(
            resultPage.getCurrent(),
            resultPage.getSize(),
            resultPage.getTotal(),
            records
        );
    }

    public TransactionResponse getTransactionById(String id) {
        Long tenantId = tenantGuard.requireTenantId();
        Long transactionId = parseRequiredLong(id, "交易ID格式不正确");

        TransactionRecordEntity transaction = transactionRecordMapper.selectOne(
            new LambdaQueryWrapper<TransactionRecordEntity>()
                .eq(TransactionRecordEntity::getId, transactionId)
                .eq(TransactionRecordEntity::getTenantId, tenantId)
        );

        if (transaction == null) {
            throw new BizException("交易不存在");
        }

        return toTransactionResponse(transaction);
    }

    /**
     * 客户侧直充已下线，请使用 /recharge/orders 创建充值订单并通过支付回调入账。
     */
    @Transactional
    public TransactionResponse recharge(RechargeRequest request) {
        tenantGuard.requireTenantId();
        tenantGuard.requireUserId();
        throw new BizException("充值接口已迁移，请使用 /recharge/orders 创建充值订单");
    }

    /**
     * 提现暂时关闭。
     * 后续应进入提现申请、审核、打款、回执流程。
     */
    @Transactional
    public TransactionResponse withdraw(WithdrawRequest request) {
        tenantGuard.requireTenantId();
        tenantGuard.requireUserId();
        throw new BizException("提现接口暂未开放，请接入提现审核流程后再启用");
    }

    /**
     * 租户间转账暂时关闭。
     * SaaS 客户钱包默认不允许互相转账，避免资金串流。
     */
    @Transactional
    public TransactionResponse transfer(TransferRequest request) {
        tenantGuard.requireTenantId();
        tenantGuard.requireUserId();
        throw new BizException("转账接口暂未开放");
    }

    /**
     * 客户侧冻结暂时关闭。
     * 后续由订单、发布任务、AI 消耗等内部业务流程调用资金冻结能力。
     */
    @Transactional
    public TransactionResponse freezeBalance(FreezeRequest request) {
        tenantGuard.requireTenantId();
        tenantGuard.requireUserId();
        throw new BizException("冻结接口暂未开放，请通过受控业务流程触发");
    }

    /**
     * 客户侧解冻暂时关闭。
     */
    @Transactional
    public TransactionResponse unfreezeBalance(UnfreezeRequest request) {
        tenantGuard.requireTenantId();
        tenantGuard.requireUserId();
        throw new BizException("解冻接口暂未开放，请通过受控业务流程触发");
    }

    private TenantWalletEntity getOrCreateTenantWalletEntity() {
        Long tenantId = tenantGuard.requireTenantId();

        TenantWalletEntity wallet = tenantWalletMapper.selectOne(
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
            tenantWalletMapper.insert(wallet);
        }

        return wallet;
    }

    private TransactionResponse toTransactionResponse(TransactionRecordEntity entity) {
        return new TransactionResponse(
            entity.id,
            entity.tenantId,
            null,
            entity.type,
            entity.amount,
            entity.balanceBefore,
            entity.balanceAfter,
            entity.description,
            null,
            null,
            "COMPLETED",
            null,
            entity.createdAt
        );
    }

    private Long parseRequiredLong(String id, String message) {
        try {
            return Long.valueOf(id);
        } catch (Exception e) {
            throw new BizException(message);
        }
    }
}
