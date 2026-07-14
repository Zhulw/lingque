package com.lingque.geo.content.generation.template;

/**
 * 内置 GEO 内容模板定义。
 */
public record ContentTemplate(
        String id,
        String name,
        String description,
        String systemPromptAddon,
        String userPromptAddon
) {
}
