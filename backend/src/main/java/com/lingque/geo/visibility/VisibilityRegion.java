package com.lingque.geo.visibility;

import java.util.List;

/** 可见度检测的地区选项（地区与角色分群维度） */
public final class VisibilityRegion {

    private VisibilityRegion() {
    }

    public record Option(String code, String label) {
    }

    public static final List<Option> OPTIONS = List.of(
            new Option("cn", "中国大陆"),
            new Option("hkmo", "中国港澳台"),
            new Option("us", "北美"),
            new Option("eu", "欧洲"),
            new Option("jp", "日本"),
            new Option("kr", "韩国"),
            new Option("sea", "东南亚"),
            new Option("global", "全球")
    );

    /** 地区代码转中文名，未识别时原样返回 */
    public static String label(String code) {
        if (code == null || code.isBlank()) {
            return "未指定";
        }
        for (Option option : OPTIONS) {
            if (option.code().equals(code)) {
                return option.label();
            }
        }
        return code;
    }
}
