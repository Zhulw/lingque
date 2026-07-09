package com.lingque.geo.subscription.dto;

import com.lingque.geo.subscription.entity.TenantSubscriptionEntity;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record TenantSubscriptionResponse(
    Long id,
    Long tenantId,
    Long planId,
    String planName,
    String planShortName,
    String status,
    OffsetDateTime startDate,
    OffsetDateTime endDate,
    Boolean autoRenew,
    String billingPeriod,
    BigDecimal totalAmount,
    BigDecimal paidAmount,
    String invoiceInfo,
    String remark,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
    public static TenantSubscriptionResponse from(TenantSubscriptionEntity entity) {
        return new TenantSubscriptionResponse(
            entity.id,
            entity.tenantId,
            entity.planId,
            null,
            null,
            entity.status,
            entity.startDate,
            entity.endDate,
            entity.autoRenew,
            entity.billingPeriod,
            entity.totalAmount,
            entity.paidAmount,
            entity.invoiceInfo,
            entity.remark,
            entity.createdAt,
            entity.updatedAt
        );
    }

    public TenantSubscriptionResponse withPlan(String planName, String planShortName) {
        return new TenantSubscriptionResponse(
            this.id,
            this.tenantId,
            this.planId,
            planName,
            planShortName,
            this.status,
            this.startDate,
            this.endDate,
            this.autoRenew,
            this.billingPeriod,
            this.totalAmount,
            this.paidAmount,
            this.invoiceInfo,
            this.remark,
            this.createdAt,
            this.updatedAt
        );
    }
}
