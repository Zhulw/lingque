package com.lingque.geo.keyword.dto;

import com.lingque.geo.keyword.entity.KeywordEntity;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record KeywordResponse(
    Long id,
    Long tenantId,
    String word,
    String category,
    String status,
    Long searchVolume,
    BigDecimal competition,
    BigDecimal trend,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
    public static KeywordResponse from(KeywordEntity entity) {
        return new KeywordResponse(
            entity.id,
            entity.tenantId,
            entity.word,
            entity.category,
            entity.status,
            entity.searchVolume,
            entity.competition,
            entity.trend,
            entity.createdAt,
            entity.updatedAt
        );
    }
}
