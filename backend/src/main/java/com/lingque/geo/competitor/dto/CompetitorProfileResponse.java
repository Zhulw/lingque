package com.lingque.geo.competitor.dto;

import java.time.OffsetDateTime;

public record CompetitorProfileResponse(
    Long id,
    Long tenantId,
    String name,
    String aliasesJson,
    String domain,
    String industry,
    String keywordsJson,
    Boolean isActive,
    OffsetDateTime createdAt
) {}
