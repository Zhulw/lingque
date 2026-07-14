package com.lingque.geo.schema.dto;

import jakarta.validation.constraints.NotBlank;

public record SchemaGenerateRequest(
    @NotBlank String schemaType,
    String name,
    @NotBlank String content,
    String sourceUrl
) {}
