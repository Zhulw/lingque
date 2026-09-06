package com.lingque.geo.asset.controller;

import com.lingque.geo.asset.dto.AssetDtos.*;
import com.lingque.geo.asset.service.AssetService;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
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
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/assets")
public class AssetController {

    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping("/page")
    public ApiResponse<PageResponse<AssetResponse>> page(
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "24") long pageSize,
            @RequestParam(required = false) String assetType,
            @RequestParam(required = false) String assetRole,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String brandProfileId,
            @RequestParam(required = false) String knowledgeItemId
    ) {
        return ApiResponse.ok(assetService.page(
                pageNo, pageSize, assetType, assetRole, keyword, brandProfileId, knowledgeItemId
        ));
    }

    @GetMapping("/summary")
    public ApiResponse<AssetSummaryResponse> summary() {
        return ApiResponse.ok(assetService.summary());
    }

    @GetMapping("/{id}")
    public ApiResponse<AssetResponse> get(@PathVariable String id) {
        return ApiResponse.ok(assetService.get(id));
    }

    @PostMapping("/upload")
    public ApiResponse<AssetResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String brandProfileId,
            @RequestParam(required = false) String assetRole,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String description
    ) {
        return ApiResponse.ok(assetService.upload(file, brandProfileId, assetRole, title, description));
    }

    @PostMapping
    public ApiResponse<AssetResponse> create(@RequestBody AssetCreateRequest request) {
        return ApiResponse.ok(assetService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<AssetResponse> update(@PathVariable String id, @RequestBody AssetUpdateRequest request) {
        return ApiResponse.ok(assetService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable String id) {
        assetService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/batch-delete")
    public ApiResponse<BatchDeleteResponse> batchDelete(@RequestBody BatchDeleteRequest request) {
        return ApiResponse.ok(assetService.batchDelete(request));
    }

    @GetMapping("/{id}/knowledge-relations")
    public ApiResponse<List<AssetRelationResponse>> listRelations(@PathVariable String id) {
        return ApiResponse.ok(assetService.listAssetRelations(id));
    }

    @PostMapping("/{id}/knowledge-relations")
    public ApiResponse<AssetRelationResponse> createRelation(
            @PathVariable String id,
            @RequestBody AssetRelationRequest request
    ) {
        return ApiResponse.ok(assetService.createRelation(new AssetRelationRequest(
                id,
                request.knowledgeItemId(),
                request.relationType(),
                request.evidenceStrength(),
                request.quoteText(),
                request.pageNo(),
                request.remark()
        )));
    }

    @DeleteMapping("/{id}/knowledge-relations/{relationId}")
    public ApiResponse<Void> deleteRelation(
            @PathVariable String id,
            @PathVariable String relationId
    ) {
        assetService.deleteRelation(id, relationId);
        return ApiResponse.ok();
    }

    @GetMapping("/knowledge-items/{knowledgeItemId}/relations")
    public ApiResponse<List<AssetRelationResponse>> listKnowledgeItemRelations(
            @PathVariable String knowledgeItemId
    ) {
        return ApiResponse.ok(assetService.listKnowledgeItemRelations(knowledgeItemId));
    }
}
