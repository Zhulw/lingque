package com.lingque.geo.recheck.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.recheck.dto.ArticleRecheckResultResponse;
import com.lingque.geo.recheck.dto.ArticleRecheckRunRequest;
import com.lingque.geo.recheck.dto.ArticleRecheckRunResponse;
import com.lingque.geo.recheck.service.ArticleRecheckService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/recheck")
public class ArticleRecheckController {

    private final ArticleRecheckService articleRecheckService;

    public ArticleRecheckController(ArticleRecheckService articleRecheckService) {
        this.articleRecheckService = articleRecheckService;
    }

    @PostMapping("/articles/{articleId}/runs")
    public ApiResponse<ArticleRecheckRunResponse> startRun(
            @PathVariable String articleId,
            @RequestBody ArticleRecheckRunRequest request
    ) {
        return ApiResponse.ok(articleRecheckService.startRun(articleId, request));
    }

    @GetMapping("/runs/{runId}")
    public ApiResponse<ArticleRecheckRunResponse> getRun(@PathVariable String runId) {
        return ApiResponse.ok(articleRecheckService.getRun(runId));
    }

    @GetMapping("/runs/{runId}/results")
    public ApiResponse<List<ArticleRecheckResultResponse>> listResults(@PathVariable String runId) {
        return ApiResponse.ok(articleRecheckService.listResults(runId));
    }
}
