package com.lingque.geo.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
    int code,
    String message,
    T data,
    String requestId,
    Instant timestamp,
    Map<String, List<String>> errors
) {

  public static <T> ApiResponse<T> ok(T data) {
    return new ApiResponse<>(0, "success", data, null, null, null);
  }

  public static ApiResponse<Void> ok() {
    return new ApiResponse<>(0, "success", null, null, null, null);
  }

  public static ApiResponse<Void> fail(int code, String message) {
    return new ApiResponse<>(code, message, null, null, null, null);
  }

  public static ApiResponse<Void> fail(int code, String message, String requestId) {
    return new ApiResponse<>(code, message, null, requestId, null, null);
  }

  public static ApiResponse<Void> failValidation(String requestId, Map<String, List<String>> errors) {
    return new ApiResponse<>(400, "参数校验失败", null, requestId, Instant.now(), errors);
  }
}
