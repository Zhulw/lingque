package com.lingque.geo.search;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.search.dto.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/search")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    /**
     * 全局搜索
     */
    @PostMapping
    public ApiResponse<SearchResponse> search(@Valid @RequestBody SearchRequest request) {
        return ApiResponse.ok(searchService.search(request));
    }

    /**
     * 快速搜索（GET方式）
     */
    @GetMapping
    public ApiResponse<SearchResponse> quickSearch(
            @RequestParam String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "10") Integer limit
    ) {
        SearchRequest request = new SearchRequest(keyword, type, limit);
        return ApiResponse.ok(searchService.search(request));
    }
}