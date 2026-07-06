package com.lingque.geo.content.generation.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record GeneratedArticleSaveRequest(
        @NotBlank(message = "生成记录ID不能为空")
        String generationRecordId,

        String title,
        String summary,
        String content,
        String contentType,
        List<String> keywords,
        List<String> tags,
        String status
) {
}
