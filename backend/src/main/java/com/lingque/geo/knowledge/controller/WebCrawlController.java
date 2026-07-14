package com.lingque.geo.knowledge.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.knowledge.dto.WebCrawlRequest;
import com.lingque.geo.knowledge.dto.WebCrawlTaskResponse;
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
     * 创建网页采集任务并异步执行抓取。
     */
    @PostMapping("/extract")
    public ApiResponse<WebCrawlTaskResponse> extract(@RequestBody WebCrawlRequest request) {
        return ApiResponse.ok(webCrawlService.createAndRun(request));
    }

    /**
     * 查询网页采集任务状态与结果。
     */
    @GetMapping("/tasks/{id}")
    public ApiResponse<WebCrawlTaskResponse> getTask(@PathVariable Long id) {
        return ApiResponse.ok(webCrawlService.getTask(id));
    }

    /**
     * 用户确认后批量导入选中的知识项，跳过重复标题。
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
