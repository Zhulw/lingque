package com.lingque.geo.crawler.controller;

import com.lingque.geo.common.progress.SseProgressEmitter;
import com.lingque.geo.common.progress.TaskProgressService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/crawler/tasks")
public class CrawlerProgressController {

    private final TaskProgressService taskProgressService;

    public CrawlerProgressController(TaskProgressService taskProgressService) {
        this.taskProgressService = taskProgressService;
    }

    @GetMapping(value = "/{id}/progress", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter progress(@PathVariable String id) {
        String taskKey = "crawler:" + id;
        return SseProgressEmitter.create(id, () -> taskProgressService.get(taskKey));
    }
}
