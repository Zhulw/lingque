package com.lingque.geo.i18n.dto;

import jakarta.validation.constraints.NotNull;

public record CrossBorderRunRequest(
    @NotNull Long localeId,
    String brandName,
    String industry
) {}
