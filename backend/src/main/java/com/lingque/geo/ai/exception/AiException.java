package com.lingque.geo.ai.exception;

import com.lingque.geo.ai.model.AiScenario;

/**
 * AI 调用统一异常。
 */
public class AiException extends RuntimeException {

    private final String providerCode;
    private final AiScenario scenario;
    private final Integer statusCode;
    private final boolean retryable;
    private final Long costMs;

    public AiException(String message, String providerCode, AiScenario scenario,
                       Integer statusCode, boolean retryable, Long costMs) {
        super(message);
        this.providerCode = providerCode;
        this.scenario = scenario;
        this.statusCode = statusCode;
        this.retryable = retryable;
        this.costMs = costMs;
    }

    public AiException(String message, Throwable cause, String providerCode, AiScenario scenario,
                       Integer statusCode, boolean retryable, Long costMs) {
        super(message, cause);
        this.providerCode = providerCode;
        this.scenario = scenario;
        this.statusCode = statusCode;
        this.retryable = retryable;
        this.costMs = costMs;
    }

    public String providerCode() {
        return providerCode;
    }

    public AiScenario scenario() {
        return scenario;
    }

    public Integer statusCode() {
        return statusCode;
    }

    public boolean retryable() {
        return retryable;
    }

    public Long costMs() {
        return costMs;
    }
}
