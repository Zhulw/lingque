package com.lingque.geo.visibility.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VisibilityRunResponse(
        Long id,
        Long tenantId,
        String name,
        String brandName,
        String industry,
        String region,
        String status,
        Integer totalJobs,
        Integer completedJobs,
        Integer failedJobs,
        BigDecimal brandMentionRate,
        BigDecimal recommendRate,
        BigDecimal visibilityScore,
        LocalDateTime createdAt,
        LocalDateTime startedAt,
        LocalDateTime completedAt
) {
}
