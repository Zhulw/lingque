package com.lingque.geo.brand.dto;

import java.util.List;

/** 多品牌相关数据传输对象 */
public final class BrandDtos {

    private BrandDtos() {}

    public record BrandItem(
            Long id,
            String name,
            List<String> aliases,
            String domain,
            String industry,
            String description,
            boolean isDefault,
            long runCount,
            String createdAt
    ) {}

    public record BrandCreateRequest(
            String name,
            List<String> aliases,
            String domain,
            String industry,
            String description
    ) {}

    public record BrandUpdateRequest(
            String name,
            List<String> aliases,
            String domain,
            String industry,
            String description
    ) {}
}
