package com.lingque.geo.schema.dto;

import java.util.List;

/**
 * Schema 校验详细结果，包含字段级别的错误信息。
 */
public record SchemaValidateResponse(
        boolean valid,
        String message,
        String detectedType,
        List<String> missingRequiredFields,
        List<String> missingRecommendedFields,
        List<String> syntaxErrors
) {
    public static SchemaValidateResponse ok(String type, List<String> missingRecommended) {
        return new SchemaValidateResponse(true, "校验通过", type, List.of(), missingRecommended, List.of());
    }

    public static SchemaValidateResponse fail(String type, List<String> missingRequired, List<String> missingRecommended, List<String> syntaxErrors) {
        StringBuilder msg = new StringBuilder();
        if (!syntaxErrors.isEmpty()) {
            msg.append("语法错误: ").append(String.join("; ", syntaxErrors));
        } else if (!missingRequired.isEmpty()) {
            msg.append("缺少必填字段: ").append(String.join(", ", missingRequired));
        } else {
            msg.append("校验通过");
        }
        if (!missingRecommended.isEmpty()) {
            msg.append(" | 建议补充: ").append(String.join(", ", missingRecommended));
        }
        return new SchemaValidateResponse(missingRequired.isEmpty() && syntaxErrors.isEmpty(), msg.toString(), type, missingRequired, missingRecommended, syntaxErrors);
    }
}
