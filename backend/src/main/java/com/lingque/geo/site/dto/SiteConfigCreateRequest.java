package com.lingque.geo.site.dto;

import jakarta.validation.constraints.NotBlank;

public record SiteConfigCreateRequest(
    @NotBlank(message = "站点名称不能为空")
    String siteName,
    String domain,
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
