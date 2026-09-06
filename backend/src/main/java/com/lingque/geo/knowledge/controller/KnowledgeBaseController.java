package com.lingque.geo.knowledge.controller;

import com.lingque.geo.asset.dto.AssetDtos.AssetCreateRequest;
import com.lingque.geo.asset.dto.AssetDtos.AssetRelationRequest;
import com.lingque.geo.asset.dto.AssetDtos.AssetRelationResponse;
import com.lingque.geo.asset.dto.AssetDtos.AssetResponse;
import com.lingque.geo.asset.service.AssetService;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.knowledge.dto.KnowledgeCitationArticleResponse;
import com.lingque.geo.knowledge.dto.KnowledgeDtos.*;
import com.lingque.geo.knowledge.service.KnowledgeBaseService;
import com.lingque.geo.knowledge.service.KnowledgeCitationService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/knowledge")
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;
    private final KnowledgeCitationService knowledgeCitationService;
    private final AssetService assetService;

    public KnowledgeBaseController(KnowledgeBaseService knowledgeBaseService,
                                   KnowledgeCitationService knowledgeCitationService,
                                   AssetService assetService) {
        this.knowledgeBaseService = knowledgeBaseService;
        this.knowledgeCitationService = knowledgeCitationService;
        this.assetService = assetService;
    }

    @GetMapping("/brand/summary")
    public ApiResponse<BrandKnowledgeSummaryResponse> brandSummary() {
        return ApiResponse.ok(knowledgeBaseService.brandSummary());
    }

    @GetMapping("/brand/items")
    public ApiResponse<List<BrandKnowledgeItemResponse>> listBrandItems(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status
    ) {
        return ApiResponse.ok(knowledgeBaseService.listBrandItems(category, keyword, status));
    }

    @GetMapping("/brand/items/{id}")
    public ApiResponse<BrandKnowledgeItemResponse> getBrandItem(@PathVariable String id) {
        return ApiResponse.ok(knowledgeBaseService.getBrandItem(id));
    }

    @PostMapping("/brand/items")
    public ApiResponse<BrandKnowledgeItemResponse> createBrandItem(@RequestBody BrandKnowledgeItemRequest request) {
        return ApiResponse.ok(knowledgeBaseService.createBrandItem(request));
    }

    @PutMapping("/brand/items/{id}")
    public ApiResponse<BrandKnowledgeItemResponse> updateBrandItem(
            @PathVariable String id,
            @RequestBody BrandKnowledgeItemRequest request
    ) {
        return ApiResponse.ok(knowledgeBaseService.updateBrandItem(id, request));
    }

    @DeleteMapping("/brand/items/{id}")
    public ApiResponse<Void> deleteBrandItem(@PathVariable String id) {
        knowledgeBaseService.deleteBrandItem(id);
        return ApiResponse.ok();
    }

    @GetMapping("/brand/items/{id}/citations")
    public ApiResponse<List<KnowledgeCitationArticleResponse>> listKnowledgeItemCitations(@PathVariable String id) {
        return ApiResponse.ok(knowledgeCitationService.findCitingArticles(id));
    }


    @GetMapping("/brand/assets")
    public ApiResponse<List<AssetResponse>> listBrandAssets(
            @RequestParam(required = false) String brandProfileId,
            @RequestParam(required = false) String knowledgeItemId,
            @RequestParam(required = false) String assetType
    ) {
        return ApiResponse.ok(assetService.listLegacy(brandProfileId, knowledgeItemId, assetType));
    }

    @PostMapping("/brand/assets")
    public ApiResponse<AssetResponse> createBrandAsset(@RequestBody AssetCreateRequest request) {
        return ApiResponse.ok(assetService.create(request));
    }

    @DeleteMapping("/brand/assets/{id}")
    public ApiResponse<Void> deleteBrandAsset(@PathVariable String id) {
        assetService.delete(id);
        return ApiResponse.ok();
    }


    @GetMapping("/brand/asset-relations")
    public ApiResponse<List<AssetRelationResponse>> listAssetRelations(
            @RequestParam String assetId
    ) {
        return ApiResponse.ok(assetService.listAssetRelations(assetId));
    }

    @GetMapping("/brand/item-relations")
    public ApiResponse<List<AssetRelationResponse>> listItemRelations(
            @RequestParam String knowledgeItemId
    ) {
        return ApiResponse.ok(assetService.listKnowledgeItemRelations(knowledgeItemId));
    }

    @PostMapping("/brand/asset-relations")
    public ApiResponse<AssetRelationResponse> createAssetRelation(
            @RequestBody AssetRelationRequest request
    ) {
        return ApiResponse.ok(assetService.createRelation(request));
    }

    @DeleteMapping("/brand/asset-relations/{id}")
    public ApiResponse<Void> deleteAssetRelation(@PathVariable String id) {
        assetService.deleteRelation(id);
        return ApiResponse.ok();
    }

}
