package com.lingque.geo.conversion.dto;

import java.util.List;

public final class ConversionTargetDtos {

    private ConversionTargetDtos() {
    }

    public record ConversionTargetRequest(
            String targetType,
            String name,
            String targetValue,
            List<String> aliases,
            String actionType,
            String description,
            String status,
            Integer priority
    ) {
    }

    public record ConversionTargetResponse(
            String id,
            String targetType,
            String name,
            String targetValue,
            List<String> aliases,
            String actionType,
            String description,
            String status,
            int priority,
            String createdAt,
            String updatedAt
    ) {
    }
}
