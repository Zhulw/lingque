package com.lingque.geo.competitor.dto;

import java.util.List;

public record CompetitorProfileCreateRequest(
    String name,
    List<String> aliases,
    String domain,
    String industry,
    List<String> keywords
) {}
