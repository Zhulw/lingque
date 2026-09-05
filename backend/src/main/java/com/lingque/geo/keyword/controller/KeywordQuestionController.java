package com.lingque.geo.keyword.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.keyword.dto.KeywordQuestionDtos.*;
import com.lingque.geo.knowledge.service.KnowledgeBaseService;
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

/**
 * Entry point for the question-oriented keyword library.
 *
 * <p>The data is still stored in keyword_question_item. Moving the HTTP boundary
 * first keeps the migration safe while the persistence code is extracted from
 * the former knowledge-base service in a following refactor.</p>
 */
@RestController
@RequestMapping("/keywords/questions")
public class KeywordQuestionController {

    private final KnowledgeBaseService knowledgeBaseService;

    public KeywordQuestionController(KnowledgeBaseService knowledgeBaseService) {
        this.knowledgeBaseService = knowledgeBaseService;
    }

    @GetMapping("/summary")
    public ApiResponse<KeywordQuestionSummaryResponse> summary() {
        return ApiResponse.ok(knowledgeBaseService.keywordSummary());
    }

    @GetMapping("/items")
    public ApiResponse<List<KeywordQuestionItemResponse>> listItems(
            @RequestParam(required = false) String itemType,
            @RequestParam(required = false) String keywordType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status
    ) {
        return ApiResponse.ok(knowledgeBaseService.listKeywordItems(itemType, keywordType, keyword, status));
    }

    @PostMapping("/items")
    public ApiResponse<KeywordQuestionItemResponse> createItem(@RequestBody KeywordQuestionItemRequest request) {
        return ApiResponse.ok(knowledgeBaseService.createKeywordItem(request));
    }

    @PutMapping("/items/{id}")
    public ApiResponse<KeywordQuestionItemResponse> updateItem(
            @PathVariable String id,
            @RequestBody KeywordQuestionItemRequest request
    ) {
        return ApiResponse.ok(knowledgeBaseService.updateKeywordItem(id, request));
    }

    @DeleteMapping("/items/{id}")
    public ApiResponse<Void> deleteItem(@PathVariable String id) {
        knowledgeBaseService.deleteKeywordItem(id);
        return ApiResponse.ok();
    }

    @GetMapping("/templates/industries")
    public ApiResponse<List<KeywordTemplateIndustryResponse>> listTemplateIndustries() {
        return ApiResponse.ok(knowledgeBaseService.listKeywordTemplateIndustries());
    }

    @GetMapping("/templates")
    public ApiResponse<List<KeywordQuestionTemplateResponse>> listTemplates(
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

    @GetMapping("/onboarding")
    public ApiResponse<KeywordOnboardingStateResponse> onboarding(
            @RequestParam(required = false) String brandProfileId
    ) {
        return ApiResponse.ok(knowledgeBaseService.keywordOnboarding(brandProfileId));
    }

    @PostMapping("/onboarding/dismiss")
    public ApiResponse<KeywordOnboardingStateResponse> dismissOnboarding(
            @RequestParam(required = false) String brandProfileId
    ) {
        return ApiResponse.ok(knowledgeBaseService.dismissKeywordOnboarding(brandProfileId));
    }

    @PostMapping("/import/templates")
    public ApiResponse<KeywordTemplateImportResponse> importTemplates(
            @RequestBody KeywordTemplateImportRequest request
    ) {
        return ApiResponse.ok(knowledgeBaseService.importKeywordTemplates(request));
    }

    @PostMapping("/import/csv")
    public ApiResponse<KeywordQuestionCsvImportResponse> importCsv(
            @RequestParam("file") MultipartFile file
    ) {
        return ApiResponse.ok(knowledgeBaseService.importKeywordQuestionsCsv(file));
    }

    @PostMapping("/expand")
    public ApiResponse<List<KeywordExpandCandidate>> expand(@RequestBody KeywordExpandRequest request) {
        return ApiResponse.ok(knowledgeBaseService.expandKeywords(request));
    }
}
