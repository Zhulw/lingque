package com.lingque.geo.site.dto;

import com.lingque.geo.site.entity.SiteConfigEntity;
import java.time.OffsetDateTime;

public record SiteConfigResponse(
    Long id,
    Long tenantId,
    String domain,
    String siteName,
    String siteDescription,
    String logoUrl,
    String faviconUrl,
    String seoKeywords,
    String seoDescription,
    String socialLinks,
    String contactInfo,
    String customCss,
    String customJs,
    Boolean isActive,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
  public static SiteConfigResponse from(SiteConfigEntity entity) {
    return new SiteConfigResponse(
        entity.id,
        entity.tenantId,
        entity.domain,
        entity.siteName,
        entity.siteDescription,
        entity.logoUrl,
        entity.faviconUrl,
        entity.seoKeywords,
        entity.seoDescription,
        entity.socialLinks,
        entity.contactInfo,
        entity.customCss,
        entity.customJs,
        entity.isActive,
        entity.createdAt,
        entity.updatedAt
    );
  }
}
