package com.lingque.geo.search.dto;

import jakarta.validation.constraints.NotBlank;

public record SearchRequest(
    @NotBlank(message = "搜索关键词不能为空")
    String keyword,
    String type,
    Integer limit
) {
    public SearchRequest {
        if (limit == null) {
            limit = 10;
        }
    }
}