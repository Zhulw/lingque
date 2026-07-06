package com.lingque.geo.content.generation.dto;

import java.util.List;

public record ArticleQualityScoreRequest(
        String title,
        String content,
        List<String> keywords,
        List<String> tags
) {
}
