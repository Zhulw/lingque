package com.lingque.geo.content.generation.dto;

import java.util.List;

public record BatchPublishRequest(
    List<String> articleIds
) {}
