package com.lingque.geo.schema.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.schema.dto.*;
import com.lingque.geo.schema.service.SchemaGeneratorService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/schema")
public class SchemaController {

    private final SchemaGeneratorService service;

    public SchemaController(SchemaGeneratorService service) {
        this.service = service;
    }

    @PostMapping("/generate")
    public ApiResponse<SchemaGenerateResponse> generate(@Valid @RequestBody SchemaGenerateRequest request) {
        return ApiResponse.ok(service.generate(request));
    }

    @PostMapping("/validate")
    public ApiResponse<SchemaValidateResponse> validate(@RequestBody SchemaValidateRequest request) {
        return ApiResponse.ok(service.validateDetailed(request));
    }

    /**
     * 为指定文章生成 Schema 并保存到文章。
     */
    @PostMapping("/articles/{articleId}/generate")
    public ApiResponse<SchemaGenerateResponse> generateForArticle(
            @PathVariable Long articleId,
            @RequestBody Map<String, String> body) {
        String schemaType = body.getOrDefault("schemaType", "Article");
        return ApiResponse.ok(service.applyToArticle(articleId, schemaType));
    }

    /**
     * 获取当前租户 Schema 使用统计。
     */
    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats() {
        return ApiResponse.ok(service.getStats());
    }

    @GetMapping("/templates")
    public ApiResponse<List<SchemaTemplateResponse>> listTemplates() {
        return ApiResponse.ok(service.listTemplates());
    }

    @GetMapping("/templates/{id}")
    public ApiResponse<SchemaTemplateResponse> getTemplate(@PathVariable Long id) {
        return ApiResponse.ok(service.getTemplate(id));
    }

    @DeleteMapping("/templates/{id}")
    public ApiResponse<Void> deleteTemplate(@PathVariable Long id) {
        service.deleteTemplate(id);
        return ApiResponse.ok(null);
    }

    /**
     * 获取支持的 Schema 类型及其元数据（必填字段、推荐字段、描述、分类）。
     */
    @GetMapping("/types")
    public ApiResponse<List<SchemaTypeMeta>> getSchemaTypes() {
        return ApiResponse.ok(SchemaTypeMeta.all());
    }
}
