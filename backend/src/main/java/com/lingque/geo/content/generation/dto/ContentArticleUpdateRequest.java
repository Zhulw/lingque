package com.lingque.geo.content.generation.dto;

import java.util.List;

public record ContentArticleUpdateRequest(
        String title,
        String summary,
        String content,
        List<String> tags,
        List<String> keywords,
        String status,
        Long assigneeId,
        String assigneeName,
        String dueDate
) {
}
