package com.lingque.geo.keyword.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.keyword.dto.KeywordQuestionDtos.*;
import com.lingque.geo.keyword.service.KeywordQuestionService;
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
 * Entry point for the canonical keyword and user-question library.
 */
@RestController
@RequestMapping("/keywords/questions")
public class KeywordQuestionController {

    private final KeywordQuestionService keywordQuestionService;

    public KeywordQuestionController(KeywordQuestionService keywordQuestionService) {
        this.keywordQuestionService = keywordQuestionService;
    }

    @GetMapping("/summary")
    public ApiResponse<KeywordQuestionSummaryResponse> summary() {
        return ApiResponse.ok(keywordQuestionService.summary());
    }

    @GetMapping("/items")
    public ApiResponse<List<KeywordQuestionItemResponse>> listItems(
            @RequestParam(required = false) String itemType,
            @RequestParam(required = false) String keywordType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status
    ) {
        return ApiResponse.ok(keywordQuestionService.listItems(itemType, keywordType, keyword, status));
    }

    @PostMapping("/items")
    public ApiResponse<KeywordQuestionItemResponse> createItem(@RequestBody KeywordQuestionItemRequest request) {
        return ApiResponse.ok(keywordQuestionService.createItem(request));
    }

    @PutMapping("/items/{id}")
    public ApiResponse<KeywordQuestionItemResponse> updateItem(
            @PathVariable String id,
            @RequestBody KeywordQuestionItemRequest request
    ) {
        return ApiResponse.ok(keywordQuestionService.updateItem(id, request));
    }

    @DeleteMapping("/items/{id}")
    public ApiResponse<Void> deleteItem(@PathVariable String id) {
        keywordQuestionService.deleteItem(id);
        return ApiResponse.ok();
    }

    @PostMapping("/import/csv")
    public ApiResponse<KeywordQuestionCsvImportResponse> importCsv(
            @RequestParam("file") MultipartFile file
    ) {
        return ApiResponse.ok(keywordQuestionService.importCsv(file));
    }

    @PostMapping("/expand")
    public ApiResponse<List<KeywordExpandCandidate>> expand(@RequestBody KeywordExpandRequest request) {
        return ApiResponse.ok(keywordQuestionService.expand(request));
    }
}
