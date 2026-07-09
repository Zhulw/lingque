package com.lingque.geo.common.exception;

import com.lingque.geo.ai.exception.AiException;
import com.lingque.geo.common.api.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(BizException.class)
  public ResponseEntity<ApiResponse<Void>> handleBizException(BizException ex) {
    logger.warn("业务异常: {}", ex.getMessage());
    return ResponseEntity
        .status(HttpStatus.BAD_REQUEST)
        .body(ApiResponse.fail(ex.getCode(), ex.getMessage()));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiResponse<Void>> handleValidationException(MethodArgumentNotValidException ex) {
    String message = "参数校验失败";
    FieldError fieldError = ex.getBindingResult().getFieldError();
    if (fieldError != null && fieldError.getDefaultMessage() != null) {
      message = fieldError.getDefaultMessage();
    }
    logger.warn("参数校验失败: {}", message);
    return ResponseEntity
        .status(HttpStatus.BAD_REQUEST)
        .body(ApiResponse.fail(400, message));
  }

  @ExceptionHandler(AiException.class)
  public ResponseEntity<ApiResponse<Void>> handleAiException(AiException ex) {
    HttpStatus status = ex.retryable() ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.BAD_REQUEST;
    int code = ex.retryable() ? 503 : 400;
    String message = ex.retryable() ? "AI 服务暂不可用，请稍后重试" : ex.getMessage();
    if (ex.retryable()) {
      logger.warn("AI 调用可重试异常: provider={}, scenario={}, status={}, costMs={}",
          ex.providerCode(), ex.scenario(), ex.statusCode(), ex.costMs());
    } else {
      logger.warn("AI 调用业务异常: provider={}, scenario={}, status={}, costMs={}",
          ex.providerCode(), ex.scenario(), ex.statusCode(), ex.costMs());
    }
    return ResponseEntity
        .status(status)
        .body(ApiResponse.fail(code, message));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ApiResponse<Void>> handleIllegalArgumentException(IllegalArgumentException ex) {
    logger.warn("非法参数: {}", ex.getMessage());
    return ResponseEntity
        .status(HttpStatus.BAD_REQUEST)
        .body(ApiResponse.fail(400, ex.getMessage()));
  }

  @ExceptionHandler(IllegalStateException.class)
  public ResponseEntity<ApiResponse<Void>> handleIllegalStateException(IllegalStateException ex) {
    logger.warn("非法状态: {}", ex.getMessage());
    return ResponseEntity
        .status(HttpStatus.BAD_REQUEST)
        .body(ApiResponse.fail(400, ex.getMessage()));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiResponse<Void>> handleException(Exception ex) {
    logger.error("系统异常", ex);
    return ResponseEntity
        .status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(ApiResponse.fail(500, "系统异常，请稍后再试"));
  }
}
