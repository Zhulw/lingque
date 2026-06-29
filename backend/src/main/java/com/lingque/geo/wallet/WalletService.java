package com.lingque.geo.wallet;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.UserContext;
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

    public WalletService(TransactionMapper transactionMapper) {
        this.transactionMapper = transactionMapper;
    }

    public WalletResponse getOrCreateWallet() {
        Long tenantId = UserContext.getTenantId();

        LambdaQueryWrapper<WalletEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WalletEntity::getTenantId, tenantId)
                .eq(WalletEntity::getDeleted, 0);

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
        }

        return WalletResponse.from(wallet);
    }

    public WalletResponse getWallet() {
        return getOrCreateWallet();
    }

    public PageResponse<TransactionResponse> getTransactionPage(long pageNo, long pageSize, String type, String status) {
        Long tenantId = UserContext.getTenantId();

        LambdaQueryWrapper<TransactionEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TransactionEntity::getTenantId, tenantId)
                .eq(TransactionEntity::getDeleted, 0);

        if (StringUtils.hasText(type)) {
            wrapper.eq(TransactionEntity::getType, type);
        }

        if (StringUtils.hasText(status)) {
            wrapper.eq(TransactionEntity::getStatus, status);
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
        Long transactionId;
        try {
            transactionId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("交易ID格式不正确");
        }

        TransactionEntity transaction = transactionMapper.selectById(transactionId);
        if (transaction == null || transaction.deleted == 1) {
            throw new BizException("交易不存在");
        }

        Long currentTenantId = UserContext.getTenantId();
        if (currentTenantId != null && !currentTenantId.equals(transaction.tenantId)) {
            throw new BizException("无权访问该交易");
        }

        return TransactionResponse.from(transaction);
    }

    /**
     * 充值功能
     */
    @Transactional
    public TransactionResponse recharge(RechargeRequest request) {
        Long tenantId = UserContext.getTenantId();
        Long userId = UserContext.getUserId();

        WalletEntity wallet = getOrCreateWalletEntity();

        BigDecimal balanceBefore = wallet.balance;
        BigDecimal balanceAfter = balanceBefore.add(request.amount());

        wallet.balance = balanceAfter;
        wallet.totalIncome = wallet.totalIncome.add(request.amount());
        updateById(wallet);

        TransactionEntity transaction = new TransactionEntity();
        transaction.tenantId = tenantId;
        transaction.walletId = wallet.id;
        transaction.type = "RECHARGE";
        transaction.amount = request.amount();
        transaction.balanceBefore = balanceBefore;
        transaction.balanceAfter = balanceAfter;
        transaction.description = request.description() != null ? request.description() : "账户充值";
        transaction.relatedType = "PAYMENT";
        transaction.status = "COMPLETED";
        transaction.createdBy = userId;
        transaction.deleted = 0;
        transactionMapper.insert(transaction);

        return TransactionResponse.from(transaction);
    }

    /**
     * 提现功能
     */
    @Transactional
    public TransactionResponse withdraw(WithdrawRequest request) {
        Long tenantId = UserContext.getTenantId();
        Long userId = UserContext.getUserId();

        WalletEntity wallet = getOrCreateWalletEntity();

        BigDecimal availableBalance = wallet.balance.subtract(wallet.frozenBalance);
        if (availableBalance.compareTo(request.amount()) < 0) {
            throw new BizException("可用余额不足");
        }

        BigDecimal balanceBefore = wallet.balance;
        BigDecimal balanceAfter = balanceBefore.subtract(request.amount());

        wallet.balance = balanceAfter;
        wallet.totalExpense = wallet.totalExpense.add(request.amount());
        updateById(wallet);

        TransactionEntity transaction = new TransactionEntity();
        transaction.tenantId = tenantId;
        transaction.walletId = wallet.id;
        transaction.type = "WITHDRAW";
        transaction.amount = request.amount();
        transaction.balanceBefore = balanceBefore;
        transaction.balanceAfter = balanceAfter;
        transaction.description = request.description() != null ? request.description() : "账户提现";
        transaction.relatedType = "WITHDRAWAL";
        transaction.status = "PENDING";
        transaction.createdBy = userId;
        transaction.deleted = 0;
        transactionMapper.insert(transaction);

        return TransactionResponse.from(transaction);
    }

    /**
     * 转账功能
     */
    @Transactional
    public TransactionResponse transfer(TransferRequest request) {
        Long tenantId = UserContext.getTenantId();
        Long userId = UserContext.getUserId();

        WalletEntity sourceWallet = getOrCreateWalletEntity();

        BigDecimal availableBalance = sourceWallet.balance.subtract(sourceWallet.frozenBalance);
        if (availableBalance.compareTo(request.amount()) < 0) {
            throw new BizException("可用余额不足");
        }

        WalletEntity targetWallet = getById(request.targetWalletId());
        if (targetWallet == null || targetWallet.deleted == 1) {
            throw new BizException("目标钱包不存在");
        }

        // 扣除源钱包余额
        BigDecimal sourceBalanceBefore = sourceWallet.balance;
        BigDecimal sourceBalanceAfter = sourceBalanceBefore.subtract(request.amount());
        sourceWallet.balance = sourceBalanceAfter;
        sourceWallet.totalExpense = sourceWallet.totalExpense.add(request.amount());
        updateById(sourceWallet);

        // 增加目标钱包余额
        BigDecimal targetBalanceBefore = targetWallet.balance;
        BigDecimal targetBalanceAfter = targetBalanceBefore.add(request.amount());
        targetWallet.balance = targetBalanceAfter;
        targetWallet.totalIncome = targetWallet.totalIncome.add(request.amount());
        updateById(targetWallet);

        // 创建源钱包交易记录
        TransactionEntity sourceTransaction = new TransactionEntity();
        sourceTransaction.tenantId = tenantId;
        sourceTransaction.walletId = sourceWallet.id;
        sourceTransaction.type = "TRANSFER_OUT";
        sourceTransaction.amount = request.amount();
        sourceTransaction.balanceBefore = sourceBalanceBefore;
        sourceTransaction.balanceAfter = sourceBalanceAfter;
        sourceTransaction.description = request.description() != null ? request.description() : "转账支出";
        sourceTransaction.relatedType = "TRANSFER";
        sourceTransaction.relatedId = targetWallet.id;
        sourceTransaction.status = "COMPLETED";
        sourceTransaction.createdBy = userId;
        sourceTransaction.deleted = 0;
        transactionMapper.insert(sourceTransaction);

        // 创建目标钱包交易记录
        TransactionEntity targetTransaction = new TransactionEntity();
        targetTransaction.tenantId = targetWallet.tenantId;
        targetTransaction.walletId = targetWallet.id;
        targetTransaction.type = "TRANSFER_IN";
        targetTransaction.amount = request.amount();
        targetTransaction.balanceBefore = targetBalanceBefore;
        targetTransaction.balanceAfter = targetBalanceAfter;
        targetTransaction.description = request.description() != null ? request.description() : "转账收入";
        targetTransaction.relatedType = "TRANSFER";
        targetTransaction.relatedId = sourceWallet.id;
        targetTransaction.status = "COMPLETED";
        targetTransaction.createdBy = userId;
        targetTransaction.deleted = 0;
        transactionMapper.insert(targetTransaction);

        return TransactionResponse.from(sourceTransaction);
    }

    /**
     * 冻结余额
     */
    @Transactional
    public TransactionResponse freezeBalance(FreezeRequest request) {
        Long tenantId = UserContext.getTenantId();
        Long userId = UserContext.getUserId();

        WalletEntity wallet = getOrCreateWalletEntity();

        BigDecimal availableBalance = wallet.balance.subtract(wallet.frozenBalance);
        if (availableBalance.compareTo(request.amount()) < 0) {
            throw new BizException("可用余额不足，无法冻结");
        }

        BigDecimal frozenBefore = wallet.frozenBalance;
        BigDecimal frozenAfter = frozenBefore.add(request.amount());

        wallet.frozenBalance = frozenAfter;
        updateById(wallet);

        TransactionEntity transaction = new TransactionEntity();
        transaction.tenantId = tenantId;
        transaction.walletId = wallet.id;
        transaction.type = "FREEZE";
        transaction.amount = request.amount();
        transaction.balanceBefore = wallet.balance;
        transaction.balanceAfter = wallet.balance;
        transaction.description = request.reason() != null ? request.reason() : "余额冻结";
        transaction.relatedType = request.relatedType();
        transaction.relatedId = request.relatedId();
        transaction.status = "COMPLETED";
        transaction.createdBy = userId;
        transaction.deleted = 0;
        transactionMapper.insert(transaction);

        return TransactionResponse.from(transaction);
    }

    /**
     * 解冻余额
     */
    @Transactional
    public TransactionResponse unfreezeBalance(UnfreezeRequest request) {
        Long tenantId = UserContext.getTenantId();
        Long userId = UserContext.getUserId();

        WalletEntity wallet = getOrCreateWalletEntity();

        if (wallet.frozenBalance.compareTo(request.amount()) < 0) {
            throw new BizException("冻结余额不足，无法解冻指定金额");
        }

        BigDecimal frozenBefore = wallet.frozenBalance;
        BigDecimal frozenAfter = frozenBefore.subtract(request.amount());

        wallet.frozenBalance = frozenAfter;
        updateById(wallet);

        TransactionEntity transaction = new TransactionEntity();
        transaction.tenantId = tenantId;
        transaction.walletId = wallet.id;
        transaction.type = "UNFREEZE";
        transaction.amount = request.amount();
        transaction.balanceBefore = wallet.balance;
        transaction.balanceAfter = wallet.balance;
        transaction.description = request.reason() != null ? request.reason() : "余额解冻";
        transaction.relatedType = "UNFREEZE";
        transaction.relatedId = request.transactionId() != null ? Long.valueOf(request.transactionId()) : null;
        transaction.status = "COMPLETED";
        transaction.createdBy = userId;
        transaction.deleted = 0;
        transactionMapper.insert(transaction);

        return TransactionResponse.from(transaction);
    }

    /**
     * 获取或创建钱包实体（内部方法）
     */
    private WalletEntity getOrCreateWalletEntity() {
        Long tenantId = UserContext.getTenantId();

        LambdaQueryWrapper<WalletEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WalletEntity::getTenantId, tenantId)
                .eq(WalletEntity::getDeleted, 0);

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
        }

        return wallet;
    }
}
