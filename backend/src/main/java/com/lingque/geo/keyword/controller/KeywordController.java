package com.lingque.geo.keyword.controller;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.keyword.dto.*;
import com.lingque.geo.keyword.service.IntentGraphService;
import com.lingque.geo.keyword.service.KeywordService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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

    /**
     * P1-7: 6 大行业解决方案模板库 API
     */
    @GetMapping("/industry-templates")
    public ApiResponse<List<IndustryTemplateDto>> getIndustryTemplates() {
        return ApiResponse.ok(intentGraphService.getIndustryTemplates());
    }

    /**
     * P1-7: 一键应用行业模板词库
     */
    @PostMapping("/apply-template")
    public ApiResponse<Integer> applyIndustryTemplate(@RequestParam String templateCode) {
        Long tenantId = tenantGuard.requireTenantId();
        var templates = intentGraphService.getIndustryTemplates();
        var target = templates.stream().filter(t -> t.code().equals(templateCode)).findFirst();
        if (target.isEmpty()) {
            return ApiResponse.ok(0);
        }
        int count = 0;
        for (var item : target.get().keywords()) {
            try {
                keywordService.create(new KeywordCreateRequest(
                    item.word(),
                    item.category(),
                    "ACTIVE",
                    1500L,
                    new java.math.BigDecimal("0.42"),
                    new java.math.BigDecimal("1.18"),
                    item.intentStage(),
                    item.cluster(),
                    item.intentScore(),
                    item.targetPrompt()
                ));
                count++;
            } catch (Exception ignored) {}
        }
        return ApiResponse.ok(count);
    }
}
