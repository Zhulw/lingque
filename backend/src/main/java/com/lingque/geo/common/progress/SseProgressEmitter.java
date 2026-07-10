package com.lingque.geo.common.progress;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 通用 SSE 进度推送构造器。
 */
public class SseProgressEmitter {

    private static final long HEARTBEAT_MS = 2_000L;
    private static final long TIMEOUT_MS = 300_000L;

    private static final ScheduledExecutorService SCHEDULER = Executors.newScheduledThreadPool(4, r -> {
        Thread t = new Thread(r, "sse-progress-emitter");
        t.setDaemon(true);
        return t;
    });

    public static SseEmitter create(String taskId, Supplier<TaskProgressService.ProgressState> stateSupplier) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);

        Runnable task = new Runnable() {
            @Override
            public void run() {
                try {
                    TaskProgressService.ProgressState state = stateSupplier.get();
                    if (state == null) {
                        emitter.send(SseEmitter.event()
                                .name("progress")
                                .data(Map.of(
                                        "taskId", taskId,
                                        "stage", "unknown",
                                        "percent", 0,
                                        "status", "running",
                                        "message", "等待进度数据"
                                )));
                    } else {
                        emitter.send(SseEmitter.event()
                                .name("progress")
                                .data(Map.of(
                                        "taskId", state.taskKey(),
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
                    SCHEDULER.schedule(this, HEARTBEAT_MS, TimeUnit.MILLISECONDS);
                } catch (IOException e) {
                    emitter.completeWithError(e);
                } catch (IllegalStateException e) {
                    emitter.complete();
                }
            }
        };

        SCHEDULER.schedule(task, 0, TimeUnit.MILLISECONDS);
        return emitter;
    }
}
