package com.lingque.geo.contenthealth.dto;

import jakarta.validation.constraints.NotBlank;

public record ContentHealthAuditRequest(
    @NotBlank String title,
    String sourceUrl,
    Long articleId,
    @NotBlank String content
) {}
