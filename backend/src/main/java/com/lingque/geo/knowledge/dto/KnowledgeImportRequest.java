package com.lingque.geo.knowledge.dto;

import jakarta.validation.constraints.NotBlank;

public record KnowledgeImportRequest(
        @NotBlank(message = "知识项分类不能为空")
        String category,

        String title,

        String tags,

        String sourceUrl
) {
}
