package com.lingque.geo.visibility;

import java.util.List;

/** 检测模型（AI Provider）代码与展示名映射 */
public final class VisibilityProviderNames {

    private VisibilityProviderNames() {
    }

    public record Option(String code, String name) {
    }

    public static final List<Option> OPTIONS = List.of(
            new Option("deepseek", "DeepSeek"),
            new Option("doubao", "豆包"),
            new Option("qwen", "通义千问"),
            new Option("kimi", "Kimi"),
            new Option("baidu", "文心一言"),
            new Option("hunyuan", "腾讯混元")
    );

    /** Provider 代码转展示名，未识别时原样返回 */
    public static String label(String code) {
        if (code == null || code.isBlank()) {
            return "未指定";
        }
        for (Option option : OPTIONS) {
            if (option.code().equalsIgnoreCase(code)) {
                return option.name();
            }
        }
        return code;
    }
}
