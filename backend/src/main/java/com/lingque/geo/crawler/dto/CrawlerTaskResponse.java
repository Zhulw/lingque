package com.lingque.geo.crawler.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record CrawlerTaskResponse(
    Long id,
    String name,
    String brandName,
    String brandDomain,
    List<String> questions,
    List<String> providers,
    String status,
    Integer totalQueries,
    Integer indexedCount,
    Integer notIndexedCount,
    BigDecimal coverageRate,
    String errorMessage,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
