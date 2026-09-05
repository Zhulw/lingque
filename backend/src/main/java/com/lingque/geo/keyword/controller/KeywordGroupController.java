package com.lingque.geo.keyword.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.keyword.dto.KeywordGroupDtos.KeywordGroupDetailResponse;
import com.lingque.geo.keyword.dto.KeywordGroupDtos.KeywordGroupPreviewRequest;
import com.lingque.geo.keyword.dto.KeywordGroupDtos.KeywordGroupPreviewResponse;
import com.lingque.geo.keyword.dto.KeywordGroupDtos.KeywordGroupRequest;
import com.lingque.geo.keyword.dto.KeywordGroupDtos.KeywordGroupSummaryResponse;
import com.lingque.geo.keyword.service.KeywordGroupService;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/keywords/groups")
public class KeywordGroupController {

    private final KeywordGroupService keywordGroupService;

    public KeywordGroupController(KeywordGroupService keywordGroupService) {
        this.keywordGroupService = keywordGroupService;
    }

    @GetMapping
    public ApiResponse<List<KeywordGroupSummaryResponse>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status
    ) {
        return ApiResponse.ok(keywordGroupService.list(keyword, status));
    }

    @GetMapping("/{id}")
    public ApiResponse<KeywordGroupDetailResponse> get(@PathVariable String id) {
        return ApiResponse.ok(keywordGroupService.get(id));
    }

    @PostMapping
    public ApiResponse<KeywordGroupDetailResponse> create(@RequestBody KeywordGroupRequest request) {
        return ApiResponse.ok(keywordGroupService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<KeywordGroupDetailResponse> update(
            @PathVariable String id,
            @RequestBody KeywordGroupRequest request
    ) {
        return ApiResponse.ok(keywordGroupService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable String id) {
        keywordGroupService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/preview")
    public ApiResponse<KeywordGroupPreviewResponse> preview(@RequestBody KeywordGroupPreviewRequest request) {
        return ApiResponse.ok(keywordGroupService.preview(request));
    }
}
