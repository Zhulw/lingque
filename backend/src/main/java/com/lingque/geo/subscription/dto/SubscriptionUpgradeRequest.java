package com.lingque.geo.subscription.dto;

import jakarta.validation.constraints.NotNull;

public record SubscriptionUpgradeRequest(
    @NotNull(message = "目标套餐ID不能为空")
    Long targetPlanId
) {
}
