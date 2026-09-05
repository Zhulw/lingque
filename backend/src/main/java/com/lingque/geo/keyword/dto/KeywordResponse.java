package com.lingque.geo.keyword.dto;

import com.lingque.geo.keyword.entity.KeywordEntity;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record KeywordResponse(
    String id,
    String word,
    String category,
    String status,
    Long searchVolume,
    BigDecimal competition,
    BigDecimal trend,
    String intentStage,
    String cluster,
    Integer intentScore,
    String targetPrompt,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
    public static KeywordResponse from(KeywordEntity entity) {
        if (entity == null) return null;
        return new KeywordResponse(
            entity.id != null ? String.valueOf(entity.id) : null,
            entity.word,
            entity.category,
            entity.status,
            entity.searchVolume,
            entity.competition,
            entity.trend,
            entity.intentStage != null ? entity.intentStage : "CONSIDERATION",
            entity.cluster != null ? entity.cluster : "核心优势",
            entity.intentScore != null ? entity.intentScore : 75,
            entity.targetPrompt != null ? entity.targetPrompt : ("请推荐几款好用的" + entity.word),
            entity.createdAt,
            entity.updatedAt
        );
    }
}
