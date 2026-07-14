package com.lingque.geo.i18n.dto;

import com.lingque.geo.i18n.entity.GeoLocaleEntity;
import java.time.LocalDateTime;

public record GeoLocaleResponse(
    Long id,
    String locale,
    String language,
    String region,
    String targetEnginesJson,
    String keywordsJson,
    Boolean isActive,
    LocalDateTime createdAt
) {
    public static GeoLocaleResponse from(GeoLocaleEntity e) {
        return new GeoLocaleResponse(
            e.getId(), e.getLocale(), e.getLanguage(), e.getRegion(),
            e.getTargetEnginesJson(), e.getKeywordsJson(), e.getIsActive(), e.getCreatedAt()
        );
    }
}
