package com.lingque.geo.schema.dto;

public record SchemaGenerateResponse(
    String jsonLd,
    String schemaType,
    boolean valid,
    String validationMessage
) {}
