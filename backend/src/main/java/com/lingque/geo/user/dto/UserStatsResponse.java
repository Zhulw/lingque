package com.lingque.geo.user.dto;

public record UserStatsResponse(
    long totalUsers,
    long activeCount,
    long disabledCount,
    long tenantCount
) {}
