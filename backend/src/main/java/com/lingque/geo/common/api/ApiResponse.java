package com.lingque.geo.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.slf4j.MDC;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
    int code,
    String message,
    T data,
    String version,
    String requestId,
    String timestamp,
    Map<String, List<String>> errors
) {

  public ApiResponse(int code, String message, T data) {
    this(code, message, data, "v1", MDC.get("requestId"), Instant.now().toString(), null);
  }

  /** Compatibility constructor for handlers that already provide trace metadata. */
  public ApiResponse(int code, String message, T data, String requestId,
                     Instant timestamp, Map<String, List<String>> errors) {
    this(code, message, data, "v1",
        requestId == null ? MDC.get("requestId") : requestId,
        (timestamp == null ? Instant.now() : timestamp).toString(),
        errors);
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

  public static ApiResponse<Void> fail(int code, String message, String requestId) {
    return new ApiResponse<>(code, message, null, requestId, Instant.now(), null);
  }

  public static ApiResponse<Void> failValidation(String requestId,
                                                  Map<String, List<String>> errors) {
    return new ApiResponse<>(400, "参数校验失败", null, requestId, Instant.now(), errors);
  }
}
