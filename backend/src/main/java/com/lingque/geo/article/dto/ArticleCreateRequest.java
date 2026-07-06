package com.lingque.geo.article.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record ArticleCreateRequest(
    @NotBlank(message = "文章标题不能为空")
    String title,
    @NotBlank(message = "文章内容不能为空")
    String content,
    String summary,
    String coverImage,
    Long authorId,
    String status,
    List<String> tags,
    List<String> keywords
) {
}
