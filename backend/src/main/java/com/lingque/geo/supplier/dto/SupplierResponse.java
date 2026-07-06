package com.lingque.geo.supplier.dto;

import com.lingque.geo.supplier.entity.SupplierEntity;
import java.time.OffsetDateTime;

public record SupplierResponse(
    Long id,
    String code,
    String name,
    String type,
    String baseUrl,
    String apiDocUrl,
    Boolean hasApiKey,
    Boolean hasApiSecret,
    String signType,
    String healthPath,
    String mediaListPath,
    String orderCreatePath,
    String orderStatusPath,
    Integer priority,
    Boolean isActive,
    String description,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
    public static SupplierResponse from(SupplierEntity entity) {
        return new SupplierResponse(
            entity.id,
            entity.code,
            entity.name,
            entity.type,
            entity.baseUrl,
            entity.apiDocUrl,
            entity.apiKey != null && !entity.apiKey.isBlank(),
            entity.apiSecret != null && !entity.apiSecret.isBlank(),
            entity.signType,
            entity.healthPath,
            entity.mediaListPath,
            entity.orderCreatePath,
            entity.orderStatusPath,
            entity.priority,
            entity.isActive,
            entity.description,
            entity.createdAt,
            entity.updatedAt
        );
    }
}
