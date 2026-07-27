package com.lingque.geo.content.generation.controller;

import com.lingque.geo.content.generation.service.ContentGenerationProgressService;
import com.lingque.geo.content.generation.service.ContentGenerationProgressService.ProgressState;
import com.lingque.geo.content.generation.service.ContentGenerationService;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/content/generations")
public class ContentGenerationProgressController {

    private static final long HEARTBEAT_MS = 2_000L;
    private static final long TIMEOUT_MS = 300_000L;

    private final ContentGenerationProgressService progressService;
    private final ContentGenerationService contentGenerationService;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4);

    public ContentGenerationProgressController(ContentGenerationProgressService progressService,
                                               ContentGenerationService contentGenerationService) {
        this.progressService = progressService;
        this.contentGenerationService = contentGenerationService;
    }

    @GetMapping(value = "/{id}/progress", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter progress(@PathVariable String id, HttpServletResponse response) {
        contentGenerationService.getGeneration(id);

        response.setHeader("X-Accel-Buffering", "no");
        response.setHeader("Cache-Control", "no-cache");
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);

        emitter.onCompletion(() -> {
        });
        emitter.onTimeout(() -> {
        });
        emitter.onError((e) -> {
        });

        Runnable task = new Runnable() {
            @Override
            public void run() {
                try {
                    ProgressState state = progressService.get(id);
                    if (state == null) {
                        emitter.send(SseEmitter.event()
                                .name("progress")
                                .data(Map.of(
                                        "recordId", id,
                                        "stage", "unknown",
                                        "percent", 0,
                                        "status", "running",
                                        "message", "等待进度数据"
                                )));
                    } else {
                        emitter.send(SseEmitter.event()
                                .name("progress")
                                .data(Map.of(
                                        "recordId", state.recordId(),
                                        "stage", state.stage(),
                                        "percent", state.percent(),
                                        "status", state.status(),
                                        "message", state.message()
                                )));
                        if ("success".equals(state.status()) || "failed".equals(state.status())) {
                            emitter.complete();
                            return;
                        }
                    }
                    scheduleAgain(this);
                } catch (IOException e) {
                    emitter.completeWithError(e);
                } catch (IllegalStateException e) {
                    emitter.complete();
                }
            }

            private void scheduleAgain(Runnable task) {
                scheduler.schedule(task, HEARTBEAT_MS, TimeUnit.MILLISECONDS);
            }
        };

        scheduler.schedule(task, 0, TimeUnit.MILLISECONDS);
        return emitter;
    }

    @PreDestroy
    public void shutdown() {
        scheduler.shutdownNow();
    }
}
