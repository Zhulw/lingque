package com.lingque.geo.site.dto;

public record SiteConfigUpdateRequest(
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
    Boolean isActive
) {}
