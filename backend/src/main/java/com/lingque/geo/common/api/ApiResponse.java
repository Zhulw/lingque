package com.lingque.geo.common.api;

import java.time.Instant;
import org.slf4j.MDC;

public record ApiResponse<T>(
    int code,
    String message,
    T data,
    String version,
    String requestId,
    String timestamp
) {

  public ApiResponse(int code, String message, T data) {
    this(code, message, data, "v1", MDC.get("requestId"), Instant.now().toString());
  }

  public static <T> ApiResponse<T> ok(T data) {
    return new ApiResponse<>(0, "success", data);
  }

  public static ApiResponse<Void> ok() {
    return new ApiResponse<>(0, "success", null);
  }

  public static ApiResponse<Void> fail(int code, String message) {
    return new ApiResponse<>(code, message, null);
  }
}
