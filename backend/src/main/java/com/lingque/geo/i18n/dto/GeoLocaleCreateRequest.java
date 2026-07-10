package com.lingque.geo.i18n.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record GeoLocaleCreateRequest(
    @NotBlank String locale,
    @NotBlank String language,
    String region,
    List<String> targetEngines,
    List<String> keywords
) {}
