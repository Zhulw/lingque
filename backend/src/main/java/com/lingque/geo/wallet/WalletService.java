package com.lingque.geo.wallet;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.wallet.dto.*;
import com.lingque.geo.wallet.entity.TransactionEntity;
import com.lingque.geo.wallet.entity.WalletEntity;
import com.lingque.geo.wallet.mapper.TransactionMapper;
import com.lingque.geo.wallet.mapper.WalletMapper;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class WalletService extends ServiceImpl<WalletMapper, WalletEntity> {

    private final TransactionMapper transactionMapper;
    private final TenantGuard tenantGuard;

    public WalletService(TransactionMapper transactionMapper, TenantGuard tenantGuard) {
        this.transactionMapper = transactionMapper;
        this.tenantGuard = tenantGuard;
    }

    public WalletResponse getWallet() {
        return WalletResponse.from(getOrCreateWalletEntity());
    }

    public PageResponse<TransactionResponse> getTransactionPage(long pageNo, long pageSize, String type, String status) {
        Long tenantId = tenantGuard.requireTenantId();

        LambdaQueryWrapper<TransactionEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TransactionEntity::getTenantId, tenantId);
        wrapper.eq(TransactionEntity::getDeleted, 0);

        if (StringUtils.hasText(type)) {
            wrapper.eq(TransactionEntity::getType, type.trim());
        }

        if (StringUtils.hasText(status)) {
            wrapper.eq(TransactionEntity::getStatus, status.trim());
        }

        wrapper.orderByDesc(TransactionEntity::getCreatedAt);

        Page<TransactionEntity> resultPage = new Page<>(pageNo, pageSize);
        transactionMapper.selectPage(resultPage, wrapper);

        List<TransactionResponse> records = resultPage.getRecords()
            .stream()
            .map(TransactionResponse::from)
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

        TransactionEntity transaction = transactionMapper.selectOne(
            new LambdaQueryWrapper<TransactionEntity>()
                .eq(TransactionEntity::getId, transactionId)
                .eq(TransactionEntity::getTenantId, tenantId)
                .eq(TransactionEntity::getDeleted, 0)
        );

        if (transaction == null) {
            throw new BizException("交易不存在");
        }

        return TransactionResponse.from(transaction);
    }

    /**
     * 客户侧直充暂时关闭。
     * 后续应由支付订单 + 支付回调确认后入账，不能由前端直接传金额改余额。
     */
    @Transactional
    public TransactionResponse recharge(RechargeRequest request) {
        tenantGuard.requireTenantId();
        tenantGuard.requireUserId();
        throw new BizException("充值接口暂未开放，请接入支付订单与支付回调后再启用");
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

    private WalletEntity getOrCreateWalletEntity() {
        Long tenantId = tenantGuard.requireTenantId();

        LambdaQueryWrapper<WalletEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WalletEntity::getTenantId, tenantId);
        wrapper.eq(WalletEntity::getDeleted, 0);

        WalletEntity wallet = getOne(wrapper);

        if (wallet == null) {
            wallet = new WalletEntity();
            wallet.tenantId = tenantId;
            wallet.balance = BigDecimal.ZERO;
            wallet.frozenBalance = BigDecimal.ZERO;
            wallet.totalIncome = BigDecimal.ZERO;
            wallet.totalExpense = BigDecimal.ZERO;
            wallet.currency = "CNY";
            wallet.deleted = 0;
            save(wallet);
            return wallet;
        }

        boolean changed = false;

        if (wallet.balance == null) {
            wallet.balance = BigDecimal.ZERO;
            changed = true;
        }
        if (wallet.frozenBalance == null) {
            wallet.frozenBalance = BigDecimal.ZERO;
            changed = true;
        }
        if (wallet.totalIncome == null) {
            wallet.totalIncome = BigDecimal.ZERO;
            changed = true;
        }
        if (wallet.totalExpense == null) {
            wallet.totalExpense = BigDecimal.ZERO;
            changed = true;
        }
        if (!StringUtils.hasText(wallet.currency)) {
            wallet.currency = "CNY";
            changed = true;
        }

        if (changed) {
            updateById(wallet);
        }

        return wallet;
    }

    private Long parseRequiredLong(String id, String message) {
        try {
            return Long.valueOf(id);
        } catch (Exception e) {
            throw new BizException(message);
        }
    }
}
