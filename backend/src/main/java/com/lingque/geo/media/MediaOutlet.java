package com.lingque.geo.media;

import java.math.BigDecimal;
import java.util.List;

public record MediaOutlet(
    String id,
    String name,
    MediaCategory category,
    String region,
    String sourceType,
    List<String> aiSources,
    BigDecimal memberPrice,
    String eta,
    String rule,
    boolean allowsUrl,
    boolean allowsPhone,
    boolean allowsEmail,
    boolean active
) {}
