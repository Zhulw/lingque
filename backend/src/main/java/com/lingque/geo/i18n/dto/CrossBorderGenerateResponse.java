package com.lingque.geo.i18n.dto;

import java.util.List;
import java.util.Map;

public record CrossBorderGenerateResponse(
        String articleId,
        int generatedCount,
        List<Map<String, Object>> results
) {
}
