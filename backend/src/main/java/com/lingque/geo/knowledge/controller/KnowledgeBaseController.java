package com.lingque.geo.knowledge.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.knowledge.dto.KnowledgeCitationArticleResponse;
import com.lingque.geo.knowledge.dto.KnowledgeDtos.*;
import com.lingque.geo.knowledge.service.KnowledgeBaseService;
import com.lingque.geo.knowledge.service.KnowledgeCitationService;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/knowledge")
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;
    private final KnowledgeCitationService knowledgeCitationService;

    public KnowledgeBaseController(KnowledgeBaseService knowledgeBaseService,
                                   KnowledgeCitationService knowledgeCitationService) {
        this.knowledgeBaseService = knowledgeBaseService;
        this.knowledgeCitationService = knowledgeCitationService;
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
    public ApiResponse<List<BrandKnowledgeAssetResponse>> listBrandAssets(
            @RequestParam(required = false) String brandProfileId,
            @RequestParam(required = false) String knowledgeItemId,
            @RequestParam(required = false) String assetType
    ) {
        return ApiResponse.ok(knowledgeBaseService.listBrandAssets(brandProfileId, knowledgeItemId, assetType));
    }

    @PostMapping("/brand/assets")
    public ApiResponse<BrandKnowledgeAssetResponse> createBrandAsset(@RequestBody BrandKnowledgeAssetRequest request) {
        return ApiResponse.ok(knowledgeBaseService.createBrandAsset(request));
    }

    @DeleteMapping("/brand/assets/{id}")
    public ApiResponse<Void> deleteBrandAsset(@PathVariable String id) {
        knowledgeBaseService.deleteBrandAsset(id);
        return ApiResponse.ok();
    }


    @GetMapping("/brand/asset-relations")
    public ApiResponse<List<BrandKnowledgeAssetRelationResponse>> listAssetRelations(
            @RequestParam String assetId
    ) {
        return ApiResponse.ok(knowledgeBaseService.listAssetRelations(assetId));
    }

    @GetMapping("/brand/item-relations")
    public ApiResponse<List<BrandKnowledgeAssetRelationResponse>> listItemRelations(
            @RequestParam String knowledgeItemId
    ) {
        return ApiResponse.ok(knowledgeBaseService.listItemRelations(knowledgeItemId));
    }

    @PostMapping("/brand/asset-relations")
    public ApiResponse<BrandKnowledgeAssetRelationResponse> createAssetRelation(
            @RequestBody BrandKnowledgeAssetRelationRequest request
    ) {
        return ApiResponse.ok(knowledgeBaseService.createAssetRelation(request));
    }

    @DeleteMapping("/brand/asset-relations/{id}")
    public ApiResponse<Void> deleteAssetRelation(@PathVariable String id) {
        knowledgeBaseService.deleteAssetRelation(id);
        return ApiResponse.ok();
    }

    @GetMapping("/keywords/summary")
    public ApiResponse<KeywordQuestionSummaryResponse> keywordSummary() {
        return ApiResponse.ok(knowledgeBaseService.keywordSummary());
    }

    @GetMapping("/keywords/items")
    public ApiResponse<List<KeywordQuestionItemResponse>> listKeywordItems(
            @RequestParam(required = false) String itemType,
            @RequestParam(required = false) String keywordType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status
    ) {
        return ApiResponse.ok(knowledgeBaseService.listKeywordItems(itemType, keywordType, keyword, status));
    }

    @PostMapping("/keywords/items")
    public ApiResponse<KeywordQuestionItemResponse> createKeywordItem(@RequestBody KeywordQuestionItemRequest request) {
        return ApiResponse.ok(knowledgeBaseService.createKeywordItem(request));
    }

    @PutMapping("/keywords/items/{id}")
    public ApiResponse<KeywordQuestionItemResponse> updateKeywordItem(
            @PathVariable String id,
            @RequestBody KeywordQuestionItemRequest request
    ) {
        return ApiResponse.ok(knowledgeBaseService.updateKeywordItem(id, request));
    }

    @DeleteMapping("/keywords/items/{id}")
    public ApiResponse<Void> deleteKeywordItem(@PathVariable String id) {
        knowledgeBaseService.deleteKeywordItem(id);
        return ApiResponse.ok();
    }

    @GetMapping("/keyword-templates/industries")
    public ApiResponse<List<KeywordTemplateIndustryResponse>> listKeywordTemplateIndustries() {
        return ApiResponse.ok(knowledgeBaseService.listKeywordTemplateIndustries());
    }

    @GetMapping("/keyword-templates")
    public ApiResponse<List<KeywordQuestionTemplateResponse>> listKeywordTemplates(
            @RequestParam(required = false) String industryCode,
            @RequestParam(required = false) String subIndustryCode,
            @RequestParam(required = false) String targetAudience,
            @RequestParam(required = false) String itemType,
            @RequestParam(required = false) String keywordType,
            @RequestParam(required = false) String questionType,
            @RequestParam(required = false) String keyword
    ) {
        return ApiResponse.ok(knowledgeBaseService.listKeywordTemplates(
                industryCode,
                subIndustryCode,
                targetAudience,
                itemType,
                keywordType,
                questionType,
                keyword
        ));
    }

    @GetMapping("/keywords/onboarding")
    public ApiResponse<KeywordOnboardingStateResponse> keywordOnboarding(
            @RequestParam(required = false) String brandProfileId
    ) {
        return ApiResponse.ok(knowledgeBaseService.keywordOnboarding(brandProfileId));
    }

    @PostMapping("/keywords/onboarding/dismiss")
    public ApiResponse<KeywordOnboardingStateResponse> dismissKeywordOnboarding(
            @RequestParam(required = false) String brandProfileId
    ) {
        return ApiResponse.ok(knowledgeBaseService.dismissKeywordOnboarding(brandProfileId));
    }

    @PostMapping("/keywords/import-from-templates")
    public ApiResponse<KeywordTemplateImportResponse> importKeywordTemplates(
            @RequestBody KeywordTemplateImportRequest request
    ) {
        return ApiResponse.ok(knowledgeBaseService.importKeywordTemplates(request));
    }

    @PostMapping("/keyword-questions/import-csv")
    public ApiResponse<KeywordQuestionCsvImportResponse> importKeywordQuestionsCsv(
            @RequestParam("file") MultipartFile file
    ) {
        return ApiResponse.ok(knowledgeBaseService.importKeywordQuestionsCsv(file));
    }

    @PostMapping("/keyword-questions/expand")
    public ApiResponse<List<KeywordExpandCandidate>> expandKeywords(
            @RequestBody KeywordExpandRequest request
    ) {
        return ApiResponse.ok(knowledgeBaseService.expandKeywords(request));
    }
}
