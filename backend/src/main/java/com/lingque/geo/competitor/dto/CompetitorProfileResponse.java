package com.lingque.geo.competitor.dto;

import com.lingque.geo.competitor.entity.CompetitorProfileEntity;
import java.time.LocalDateTime;

public record CompetitorProfileResponse(
    Long id,
    String name,
    String aliasesJson,
    String domain,
    String industry,
    String keywordsJson,
    Boolean isActive,
    LocalDateTime createdAt
) {
    public static CompetitorProfileResponse from(CompetitorProfileEntity e) {
        return new CompetitorProfileResponse(
            e.getId(), e.getName(), e.getAliasesJson(), e.getDomain(),
            e.getIndustry(), e.getKeywordsJson(), e.getIsActive(), e.getCreatedAt()
        );
    }
}
