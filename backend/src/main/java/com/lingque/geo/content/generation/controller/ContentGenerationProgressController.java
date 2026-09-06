package com.lingque.geo.content.generation.controller;

import com.lingque.geo.content.generation.service.ContentGenerationProgressService;
import com.lingque.geo.content.generation.service.ContentGenerationProgressService.ProgressState;
import com.lingque.geo.content.generation.service.ContentGenerationService;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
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
        AtomicBoolean closed = new AtomicBoolean(false);
        AtomicReference<ScheduledFuture<?>> scheduled = new AtomicReference<>();

        Runnable cleanup = () -> {
            closed.set(true);
            ScheduledFuture<?> future = scheduled.getAndSet(null);
            if (future != null) {
                future.cancel(false);
            }
        };

        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(e -> cleanup.run());

        Runnable task = new Runnable() {
            @Override
            public void run() {
                if (closed.get()) {
                    return;
                }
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
                            closed.set(true);
                            emitter.complete();
                            return;
                        }
                    }
                    scheduleAgain(this);
                } catch (IOException | IllegalStateException e) {
                    // 浏览器刷新/关闭页面会让 Servlet 输出流断开。此时只需
                    // 安静释放轮询任务，不能 completeWithError，否则全局异常
                    // 处理器会尝试向已提交的 text/event-stream 写 JSON 错误体。
                    cleanup.run();
                    emitter.complete();
                }
            }

            private void scheduleAgain(Runnable task) {
                if (!closed.get()) {
                    scheduled.set(scheduler.schedule(task, HEARTBEAT_MS, TimeUnit.MILLISECONDS));
                }
            }
        };

        scheduled.set(scheduler.schedule(task, 0, TimeUnit.MILLISECONDS));
        return emitter;
    }

    @PreDestroy
    public void shutdown() {
        scheduler.shutdownNow();
    }
}
