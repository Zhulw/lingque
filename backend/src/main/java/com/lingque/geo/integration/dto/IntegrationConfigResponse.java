package com.lingque.geo.integration.dto;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.integration.entity.IntegrationConfigEntity;
import java.util.Collections;
import java.util.Map;

public record IntegrationConfigResponse(
    Long id,
    Long tenantId,
    Long userId,
    String type,
    String name,
    Boolean enabled,
    Map<String, Object> config,
    String status,
    String lastTestAt,
    String lastTestMessage,
    String createdAt,
    String updatedAt
) {
  public static IntegrationConfigResponse from(IntegrationConfigEntity entity, ObjectMapper objectMapper) {
    Map<String, Object> config = Collections.emptyMap();
    if (entity.configJson != null && !entity.configJson.isBlank()) {
      try {
        config = objectMapper.readValue(entity.configJson, new TypeReference<Map<String, Object>>() {});
      } catch (Exception ignored) {
      }
    }
    return new IntegrationConfigResponse(
        entity.id,
        entity.tenantId,
        entity.userId,
        entity.type,
        entity.name,
        entity.enabled != null && entity.enabled == 1,
        config,
        entity.status,
        entity.lastTestAt != null ? entity.lastTestAt.toString() : null,
        entity.lastTestMessage,
        entity.createdAt != null ? entity.createdAt.toString() : null,
        entity.updatedAt != null ? entity.updatedAt.toString() : null
    );
  }
}
