package com.lingque.geo.subscription.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lingque.geo.subscription.entity.RechargeOrderEntity;
import java.time.OffsetDateTime;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface RechargeOrderMapper extends BaseMapper<RechargeOrderEntity> {

    /**
     * 原子性将订单状态更新为成功。仅当订单仍处于待支付或支付中时才更新。
     *
     * @return 影响行数，1 表示成功更新，0 表示订单已是成功状态或其他终态
     */
    @Update("UPDATE recharge_order SET status = 'SUCCESS', pay_time = #{payTime}, third_trade_no = #{thirdTradeNo}, updated_at = NOW() " +
            "WHERE order_no = #{orderNo} AND status IN ('PENDING', 'PAYING')")
    int atomicMarkSuccess(@Param("orderNo") String orderNo,
                          @Param("payTime") OffsetDateTime payTime,
                          @Param("thirdTradeNo") String thirdTradeNo);
}
