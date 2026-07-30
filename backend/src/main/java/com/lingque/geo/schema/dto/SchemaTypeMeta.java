package com.lingque.geo.schema.dto;

import java.util.List;

/**
 * Schema 类型的元数据描述，用于前端可视化展示。
 */
public record SchemaTypeMeta(
        String type,
        String label,
        String category,
        String description,
        String googleSupport,
        List<String> requiredFields,
        List<String> recommendedFields
) {
    public static List<SchemaTypeMeta> all() {
        return List.of(
                new SchemaTypeMeta("Article", "文章", "内容",
                        "用于新闻、博客、专题报道等文章内容。",
                        "Google 富文本结果支持",
                        List.of("headline", "datePublished", "author", "image"),
                        List.of("dateModified", "publisher", "description", "mainEntityOfPage")),
                new SchemaTypeMeta("FAQPage", "常见问题", "内容",
                        "用于包含问答列表的页面，可在搜索结果中展开显示。",
                        "Google 富文本结果支持",
                        List.of("mainEntity"),
                        List.of("name", "description")),
                new SchemaTypeMeta("HowTo", "教程指南", "内容",
                        "用于分步骤的教程和指南内容。",
                        "Google 富文本结果支持",
                        List.of("name", "step"),
                        List.of("description", "totalTime", "image", "video")),
                new SchemaTypeMeta("Organization", "组织机构", "品牌",
                        "用于描述公司、组织或机构信息。",
                        "Google 知识面板支持",
                        List.of("name", "url"),
                        List.of("logo", "description", "sameAs", "contactPoint", "address")),
                new SchemaTypeMeta("Product", "产品", "电商",
                        "用于产品页面，可在搜索结果中显示价格和评分。",
                        "Google 富文本结果支持",
                        List.of("name", "image"),
                        List.of("description", "brand", "offers", "aggregateRating", "review")),
                new SchemaTypeMeta("BreadcrumbList", "面包屑导航", "导航",
                        "用于显示页面在网站中的层级路径。",
                        "Google 富文本结果支持",
                        List.of("itemListElement"),
                        List.of("name")),
                new SchemaTypeMeta("WebSite", "网站", "品牌",
                        "用于标识整个网站的元数据，支持站内搜索框。",
                        "Google Sitelinks 支持",
                        List.of("name", "url"),
                        List.of("potentialAction", "description", "publisher")),
                new SchemaTypeMeta("LocalBusiness", "本地商家", "本地",
                        "用于实体店面或本地服务商家。",
                        "Google 本地商家支持",
                        List.of("name", "address"),
                        List.of("telephone", "openingHours", "geo", "aggregateRating", "priceRange"))
        );
    }
}
