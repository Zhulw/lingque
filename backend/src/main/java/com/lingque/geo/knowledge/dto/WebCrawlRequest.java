package com.lingque.geo.knowledge.dto;

import java.util.List;

public record WebCrawlRequest(
    List<String> urls,
    String brandProfileId
) {}
