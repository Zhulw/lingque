package com.lingque.geo.knowledge.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.knowledge.dto.WebCrawlRequest;
import com.lingque.geo.knowledge.dto.WebCrawlResult;
import com.lingque.geo.knowledge.service.WebCrawlService;
import com.lingque.geo.knowledge.service.WebCrawlService.ImportItemRequest;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/knowledge/web-crawl")
public class WebCrawlController {

    private final WebCrawlService webCrawlService;

    public WebCrawlController(WebCrawlService webCrawlService) {
        this.webCrawlService = webCrawlService;
    }

    /**
     * 抓取 URL 并通过 AI 提取知识项（预览，不入库）。
     */
    @PostMapping("/extract")
    public ApiResponse<List<WebCrawlResult>> extract(@RequestBody WebCrawlRequest request) {
        return ApiResponse.ok(webCrawlService.extract(request));
    }

    /**
     * 用户确认后批量导入选中的知识项。
     */
    @PostMapping("/import")
    public ApiResponse<Map<String, Object>> importItems(@RequestBody ImportRequest request) {
        return ApiResponse.ok(webCrawlService.importItems(request.items(), request.brandProfileId()));
    }

    public record ImportRequest(
            String brandProfileId,
            List<ImportItemRequest> items
    ) {}
}
