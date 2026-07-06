package com.lingque.geo.search.dto;

public record SearchResultItem(
    String type,
    Long id,
    String title,
    String description,
    String url,
    Object data
) {}