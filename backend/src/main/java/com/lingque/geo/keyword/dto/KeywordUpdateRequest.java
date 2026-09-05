package com.lingque.geo.keyword.dto;

import java.math.BigDecimal;

public record KeywordUpdateRequest(
    String word,
    String category,
    String status,
    Long searchVolume,
    BigDecimal competition,
    BigDecimal trend,
    String intentStage,
    String cluster,
    Integer intentScore,
    String targetPrompt
) {}
