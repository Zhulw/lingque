package com.lingque.geo.common.exception;

import com.lingque.geo.ai.exception.AiException;
import com.lingque.geo.common.api.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  private String currentRequestId() {
    String id = MDC.get("requestId");
    return id != null ? id : "system";
  }

  private void logWithContext(String level, String msg, Throwable t) {
    if ("warn".equals(level)) {
      if (t != null) logger.warn("{} | {}", msg, t.getMessage());
      else logger.warn("{}", msg);
    } else {
      if (t != null) logger.error("{} | {}", msg, t);
      else logger.error("{}", msg);
    }
  }

  @ExceptionHandler(BizException.class)
  public ResponseEntity<ApiResponse<Void>> handleBizException(BizException ex) {
    logWithContext("warn", "业务异常: " + ex.getMessage(), null);
    HttpStatus status = HttpStatus.resolve(ex.getCode());
    if (status == null || !status.isError()) {
      status = HttpStatus.BAD_REQUEST;
    }
    String reqId = currentRequestId();
    return ResponseEntity
        .status(status)
        .body(ApiResponse.fail(ex.getCode(), ex.getMessage(), reqId));
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<ApiResponse<Void>> handleAccessDeniedException(AccessDeniedException ex) {
    logWithContext("warn", "权限不足: " + ex.getMessage(), null);
    String reqId = currentRequestId();
    return ResponseEntity
        .status(HttpStatus.FORBIDDEN)
        .body(ApiResponse.fail(403, "无权执行该操作", reqId));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiResponse<Void>> handleValidationException(MethodArgumentNotValidException ex) {
    Map<String, List<String>> errors = ex.getBindingResult().getFieldErrors().stream()
        .collect(Collectors.groupingBy(
            FieldError::getField,
            LinkedHashMap::new,
            Collectors.mapping(FieldError::getDefaultMessage, Collectors.toList())
        ));
    logger.warn("参数校验失败 | requestId={} | errors={}", currentRequestId(), errors);
    String reqId = currentRequestId();
    return ResponseEntity
        .status(HttpStatus.BAD_REQUEST)
        .body(ApiResponse.failValidation(reqId, errors));
  }

  @ExceptionHandler(AiException.class)
  public ResponseEntity<ApiResponse<Void>> handleAiException(AiException ex) {
    HttpStatus status = ex.retryable() ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.BAD_REQUEST;
    int code = ex.retryable() ? 503 : 400;
    String message = ex.retryable() ? "AI 服务暂不可用，请稍后重试" : ex.getMessage();
    String reqId = currentRequestId();
    if (ex.retryable()) {
      logger.warn("AI 可重试异常 | requestId={} | provider={} | scenario={} | status={} | costMs={}",
          reqId, ex.providerCode(), ex.scenario(), ex.statusCode(), ex.costMs());
    } else {
      logger.warn("AI 业务异常 | requestId={} | provider={} | scenario={} | status={} | costMs={}",
          reqId, ex.providerCode(), ex.scenario(), ex.statusCode(), ex.costMs());
    }
    return ResponseEntity
        .status(status)
        .body(ApiResponse.fail(code, message, reqId));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ApiResponse<Void>> handleIllegalArgumentException(IllegalArgumentException ex) {
    logWithContext("warn", "非法参数: " + ex.getMessage(), null);
    String reqId = currentRequestId();
    return ResponseEntity
        .status(HttpStatus.BAD_REQUEST)
        .body(ApiResponse.fail(400, ex.getMessage(), reqId));
  }

  @ExceptionHandler(IllegalStateException.class)
  public ResponseEntity<ApiResponse<Void>> handleIllegalStateException(IllegalStateException ex) {
    logWithContext("warn", "非法状态: " + ex.getMessage(), null);
    String reqId = currentRequestId();
    return ResponseEntity
        .status(HttpStatus.BAD_REQUEST)
        .body(ApiResponse.fail(400, ex.getMessage(), reqId));
  }

  @ExceptionHandler(NoHandlerFoundException.class)
  public ResponseEntity<ApiResponse<Void>> handleNoHandlerFoundException(NoHandlerFoundException ex) {
    logWithContext("warn", "请求路径不存在: " + ex.getRequestURL(), null);
    String reqId = currentRequestId();
    return ResponseEntity
        .status(HttpStatus.NOT_FOUND)
        .body(ApiResponse.fail(404, "请求路径不存在: " + ex.getRequestURL(), reqId));
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
    logWithContext("warn", "请求方法不支持: " + ex.getMessage(), null);
    String reqId = currentRequestId();
    return ResponseEntity
        .status(HttpStatus.METHOD_NOT_ALLOWED)
        .body(ApiResponse.fail(405, "请求方法不支持: " + ex.getMethod(), reqId));
  }

  @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
  public ResponseEntity<ApiResponse<Void>> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
    logWithContext("warn", "请求内容类型不支持: " + ex.getMessage(), null);
    String reqId = currentRequestId();
    return ResponseEntity
        .status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
        .body(ApiResponse.fail(415, "请求内容类型不支持", reqId));
  }

  @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
  public ResponseEntity<ApiResponse<Void>> handleBadRequestParameter(Exception ex) {
    logWithContext("warn", "请求参数错误: " + ex.getMessage(), null);
    String reqId = currentRequestId();
    return ResponseEntity
        .status(HttpStatus.BAD_REQUEST)
        .body(ApiResponse.fail(400, "请求参数错误: " + ex.getMessage(), reqId));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiResponse<Void>> handleException(Exception ex) {
    String reqId = currentRequestId();
    logger.error("系统异常 | requestId={}", reqId, ex);
    return ResponseEntity
        .status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(new ApiResponse<>(500, "系统异常，请稍后再试", null, reqId, Instant.now(), null));
  }
}
