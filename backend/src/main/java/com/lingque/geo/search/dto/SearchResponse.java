package com.lingque.geo.search.dto;

import java.util.List;

public record SearchResponse(
    String keyword,
    List<SearchResultItem> articles,
    List<SearchResultItem> keywords,
    List<SearchResultItem> media,
    Integer total
) {}