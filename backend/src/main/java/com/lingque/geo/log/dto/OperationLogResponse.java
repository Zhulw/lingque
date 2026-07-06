package com.lingque.geo.log.dto;

import com.lingque.geo.log.entity.OperationLogEntity;
import java.time.OffsetDateTime;

public record OperationLogResponse(
    Long id,
    Long tenantId,
    Long userId,
    String username,
    String module,
    String operation,
    String description,
    String requestMethod,
    String requestUrl,
    String requestParams,
    Integer responseStatus,
    String ipAddress,
    String userAgent,
    Long executionTime,
    OffsetDateTime createdAt
) {
  public static OperationLogResponse from(OperationLogEntity entity) {
    return new OperationLogResponse(
        entity.id,
        entity.tenantId,
        entity.userId,
        entity.username,
        entity.module,
        entity.operation,
        entity.description,
        entity.requestMethod,
        entity.requestUrl,
        entity.requestParams,
        entity.responseStatus,
        entity.ipAddress,
        entity.userAgent,
        entity.executionTime,
        entity.createdAt
    );
  }
}
