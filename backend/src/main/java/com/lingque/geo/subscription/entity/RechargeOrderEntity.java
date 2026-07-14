package com.lingque.geo.subscription.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@TableName("recharge_order")
public class RechargeOrderEntity {

    @TableId(type = IdType.ASSIGN_ID)
    public Long id;
    public String orderNo;
    public Long tenantId;
    public BigDecimal amount;
    public String channel;
    public String status;
    public OffsetDateTime expireTime;
    public OffsetDateTime payTime;
    public String thirdTradeNo;
    public String notifyRaw;
    @TableField(fill = FieldFill.INSERT)
    public OffsetDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    public OffsetDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public OffsetDateTime getExpireTime() { return expireTime; }
    public void setExpireTime(OffsetDateTime expireTime) { this.expireTime = expireTime; }
    public OffsetDateTime getPayTime() { return payTime; }
    public void setPayTime(OffsetDateTime payTime) { this.payTime = payTime; }
    public String getThirdTradeNo() { return thirdTradeNo; }
    public void setThirdTradeNo(String thirdTradeNo) { this.thirdTradeNo = thirdTradeNo; }
    public String getNotifyRaw() { return notifyRaw; }
    public void setNotifyRaw(String notifyRaw) { this.notifyRaw = notifyRaw; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
