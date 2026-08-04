package com.lingque.geo.integration.dto;

import java.util.Map;

public record IntegrationConfigRequest(
    String type,
    String name,
    Boolean enabled,
    Map<String, Object> config
) {
}
