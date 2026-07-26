package com.lingque.geo.subscription.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lingque.geo.subscription.entity.RechargeOrderEntity;
import java.time.OffsetDateTime;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface RechargeOrderMapper extends BaseMapper<RechargeOrderEntity> {

    /**
     * 原子性将订单状态更新为成功。真实渠道可能在本地超时关闭后才送达成功回调，
     * 因此已关闭订单也允许在验签、订单号和金额校验通过后入账。
     *
     * @return 影响行数，1 表示成功更新，0 表示订单已是成功状态或其他终态
     */
    @Update("UPDATE recharge_order SET status = 'SUCCESS', pay_time = #{payTime}, third_trade_no = #{thirdTradeNo}, updated_at = NOW() " +
            "WHERE order_no = #{orderNo} AND status IN ('PENDING', 'PAYING', 'CLOSED')")
    int atomicMarkSuccess(@Param("orderNo") String orderNo,
                          @Param("payTime") OffsetDateTime payTime,
                          @Param("thirdTradeNo") String thirdTradeNo);
}
