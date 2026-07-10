package com.lingque.geo.schema.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.schema.dto.*;
import com.lingque.geo.schema.service.SchemaGeneratorService;
import jakarta.validation.Valid;
import java.util.List;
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
    public ApiResponse<SchemaGenerateResponse> validate(@RequestBody SchemaValidateRequest request) {
        return ApiResponse.ok(service.validate(request));
    }

    @GetMapping("/templates")
    public ApiResponse<List<SchemaTemplateResponse>> listTemplates() {
        return ApiResponse.ok(service.listTemplates());
    }

    @GetMapping("/templates/{id}")
    public ApiResponse<SchemaTemplateResponse> getTemplate(@PathVariable Long id) {
        return ApiResponse.ok(service.getTemplate(id));
    }
}
