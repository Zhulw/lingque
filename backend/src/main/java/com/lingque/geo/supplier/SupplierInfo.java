package com.lingque.geo.supplier;

public record SupplierInfo(
    String code,
    String name,
    String mode,
    String endpoint,
    String apiDocUrl,
    int priority,
    boolean active,
    boolean hasApiKey,
    boolean hasApiSecret,
    String note
) {}
