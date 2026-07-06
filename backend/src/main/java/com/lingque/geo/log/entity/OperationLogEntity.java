package com.lingque.geo.log.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.OffsetDateTime;

@TableName("operation_log")
public class OperationLogEntity {
  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public Long tenantId;

  public Long userId;

  public String username;

  public String module;

  public String operation;

  public String description;

  public String requestMethod;

  public String requestUrl;

  public String requestParams;

  public Integer responseStatus;

  public String ipAddress;

  public String userAgent;

  public Long executionTime;

  @TableField(fill = FieldFill.INSERT)
  public OffsetDateTime createdAt;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }
  public Long getTenantId() { return tenantId; }
  public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
  public Long getUserId() { return userId; }
  public void setUserId(Long userId) { this.userId = userId; }
  public String getUsername() { return username; }
  public void setUsername(String username) { this.username = username; }
  public String getModule() { return module; }
  public void setModule(String module) { this.module = module; }
  public String getOperation() { return operation; }
  public void setOperation(String operation) { this.operation = operation; }
  public String getDescription() { return description; }
  public void setDescription(String description) { this.description = description; }
  public String getRequestMethod() { return requestMethod; }
  public void setRequestMethod(String requestMethod) { this.requestMethod = requestMethod; }
  public String getRequestUrl() { return requestUrl; }
  public void setRequestUrl(String requestUrl) { this.requestUrl = requestUrl; }
  public String getRequestParams() { return requestParams; }
  public void setRequestParams(String requestParams) { this.requestParams = requestParams; }
  public Integer getResponseStatus() { return responseStatus; }
  public void setResponseStatus(Integer responseStatus) { this.responseStatus = responseStatus; }
  public String getIpAddress() { return ipAddress; }
  public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
  public String getUserAgent() { return userAgent; }
  public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
  public Long getExecutionTime() { return executionTime; }
  public void setExecutionTime(Long executionTime) { this.executionTime = executionTime; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
