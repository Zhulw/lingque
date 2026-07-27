package com.lingque.geo.knowledge.controller;

import com.lingque.geo.common.progress.SseProgressEmitter;
import com.lingque.geo.common.progress.TaskProgressService;
import com.lingque.geo.knowledge.service.WebCrawlService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/knowledge/web-crawl/tasks")
public class WebCrawlProgressController {

    private final TaskProgressService taskProgressService;
    private final WebCrawlService webCrawlService;

    public WebCrawlProgressController(TaskProgressService taskProgressService, WebCrawlService webCrawlService) {
        this.taskProgressService = taskProgressService;
        this.webCrawlService = webCrawlService;
    }

    @GetMapping(value = "/{id}/progress", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter progress(@PathVariable String id) {
        Long taskId;
        try {
            taskId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new com.lingque.geo.common.exception.BizException("任务ID格式不正确");
        }
        webCrawlService.getTask(taskId);

        return SseProgressEmitter.create(id, () -> taskProgressService.get("webcrawl:" + id));
    }
}
