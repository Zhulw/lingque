package com.lingque.geo.content.generation.dto;

import java.util.List;

public record ArticleOptimizeRequest(
        List<String> suggestionIds,
        boolean optimizeAll,
        String provider
) {
}
