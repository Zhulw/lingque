package com.lingque.geo.subscription.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lingque.geo.subscription.entity.TenantWalletEntity;
import java.math.BigDecimal;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface TenantWalletMapper extends BaseMapper<TenantWalletEntity> {

    /**
     * 原子性扣减余额。仅当余额充足时更新。
     *
     * @return 影响行数，1 表示扣减成功，0 表示余额不足
     */
    @Update("UPDATE tenant_wallet SET balance = balance - #{amount}, total_expense = total_expense + #{amount}, updated_at = NOW() " +
            "WHERE tenant_id = #{tenantId} AND balance >= #{amount}")
    int atomicDeduct(@Param("tenantId") Long tenantId, @Param("amount") BigDecimal amount);

    /**
     * 原子性增加余额。
     */
    @Update("UPDATE tenant_wallet SET balance = balance + #{amount}, total_income = total_income + #{amount}, updated_at = NOW() " +
            "WHERE tenant_id = #{tenantId}")
    int atomicCredit(@Param("tenantId") Long tenantId, @Param("amount") BigDecimal amount);

    /**
     * 原子性退款入账（只增加余额，不计入收入）。
     */
    @Update("UPDATE tenant_wallet SET balance = balance + #{amount}, updated_at = NOW() " +
            "WHERE tenant_id = #{tenantId}")
    int atomicRefund(@Param("tenantId") Long tenantId, @Param("amount") BigDecimal amount);
}
