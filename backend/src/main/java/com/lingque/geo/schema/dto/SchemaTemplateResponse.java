package com.lingque.geo.schema.dto;

import com.lingque.geo.schema.entity.SchemaTemplateEntity;
import java.time.LocalDateTime;

public record SchemaTemplateResponse(
    Long id,
    String name,
    String schemaType,
    String jsonLd,
    Boolean isValid,
    String validationMessage,
    LocalDateTime createdAt
) {
    public static SchemaTemplateResponse from(SchemaTemplateEntity e) {
        return new SchemaTemplateResponse(
            e.getId(), e.getName(), e.getSchemaType(),
            e.getJsonLd(), e.getIsValid(), e.getValidationMessage(), e.getCreatedAt()
        );
    }
}
