package com.lingque.geo.knowledge.dto;

import java.util.List;

public record WebCrawlResult(
    String url,
    String pageTitle,
    List<ExtractedKnowledgeItem> items
) {
    public record ExtractedKnowledgeItem(
        String category,
        String title,
        String content,
        int confidenceScore
    ) {}
}
