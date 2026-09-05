package com.lingque.geo.keyword.dto;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

public record KeywordCreateRequest(
    @NotBlank(message = "关键词不能为空") String word,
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
