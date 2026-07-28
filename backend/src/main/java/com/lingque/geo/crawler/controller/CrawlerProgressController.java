package com.lingque.geo.crawler.controller;

import com.lingque.geo.common.progress.SseProgressEmitter;
import com.lingque.geo.common.progress.TaskProgressService;
import com.lingque.geo.crawler.service.CrawlerService;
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
    private final CrawlerService crawlerService;

    public CrawlerProgressController(TaskProgressService taskProgressService, CrawlerService crawlerService) {
        this.taskProgressService = taskProgressService;
        this.crawlerService = crawlerService;
    }

    @GetMapping(value = "/{id}/progress", produces = "text/event-stream;charset=UTF-8")
    public SseEmitter progress(@PathVariable String id) {
        Long taskId;
        try {
            taskId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new com.lingque.geo.common.exception.BizException("任务ID格式不正确");
        }
        com.lingque.geo.crawler.dto.CrawlerTaskResponse task = crawlerService.getTask(taskId);
        String taskKey = "crawler:" + id;
        return SseProgressEmitter.create(id, () -> {
            TaskProgressService.ProgressState state = taskProgressService.get(taskKey);
            if (state == null && task != null && ("COMPLETED".equals(task.status()) || "FAILED".equals(task.status()))) {
                boolean isSuccess = "COMPLETED".equals(task.status());
                return new TaskProgressService.ProgressState(
                        taskKey,
                        isSuccess ? "complete" : "failed",
                        isSuccess ? 100 : 0,
                        isSuccess ? "success" : "failed",
                        isSuccess ? "抓取完成" : (task.errorMessage() != null ? task.errorMessage() : "抓取失败")
                );
            }
            return state;
        });
    }
}
