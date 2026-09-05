package com.lingque.geo.keyword.controller;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.keyword.dto.*;
import com.lingque.geo.keyword.service.IntentGraphService;
import com.lingque.geo.keyword.service.KeywordService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/keywords")
public class KeywordController {

    private final KeywordService keywordService;
    private final IntentGraphService intentGraphService;
    private final TenantGuard tenantGuard;

    public KeywordController(
        KeywordService keywordService,
        IntentGraphService intentGraphService,
        TenantGuard tenantGuard
    ) {
        this.keywordService = keywordService;
        this.intentGraphService = intentGraphService;
        this.tenantGuard = tenantGuard;
    }

    @PostMapping
    public ApiResponse<KeywordResponse> create(@Valid @RequestBody KeywordCreateRequest request) {
        return ApiResponse.ok(keywordService.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<KeywordResponse> getById(@PathVariable String id) {
        return ApiResponse.ok(keywordService.getById(id));
    }

    @GetMapping
    public ApiResponse<PageResponse<KeywordResponse>> page(
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword
    ) {
        return ApiResponse.ok(keywordService.page(pageNo, pageSize, category, status, keyword));
    }

    @PutMapping("/{id}")
    public ApiResponse<KeywordResponse> update(
            @PathVariable String id,
            @Valid @RequestBody KeywordUpdateRequest request
    ) {
        return ApiResponse.ok(keywordService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable String id) {
        keywordService.delete(id);
        return ApiResponse.ok();
    }

    /**
     * P0-1: 意图图谱与聚类分析 API
     */
    @GetMapping("/intent-graph")
    public ApiResponse<IntentGraphDto> getIntentGraph() {
        Long tenantId = tenantGuard.requireTenantId();
        return ApiResponse.ok(intentGraphService.buildIntentGraph(tenantId));
    }

}
