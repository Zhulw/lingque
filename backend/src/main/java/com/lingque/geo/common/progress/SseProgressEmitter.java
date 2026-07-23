package com.lingque.geo.common.progress;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 通用 SSE 进度推送构造器。
 */
public class SseProgressEmitter {

    private static final long HEARTBEAT_MS = 2_000L;
    // SSE 连接最长保持 5 分钟
    private static final long TIMEOUT_MS = 300_000L;
    // 当任务进度状态连续 null 超过此次数（约 20 秒），认为任务已无效，主动关闭 SSE
    private static final int MAX_NULL_COUNT = 10;

    private static final ScheduledExecutorService SCHEDULER = Executors.newScheduledThreadPool(4, r -> {
        Thread t = new Thread(r, "sse-progress-emitter");
        t.setDaemon(true);
        return t;
    });

    public static SseEmitter create(String taskId, Supplier<TaskProgressService.ProgressState> stateSupplier) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        AtomicInteger nullCount = new AtomicInteger(0);

        Runnable task = new Runnable() {
            @Override
            public void run() {
                try {
                    TaskProgressService.ProgressState state = stateSupplier.get();
                    if (state == null) {
                        int count = nullCount.incrementAndGet();
                        if (count >= MAX_NULL_COUNT) {
                            // 任务进度长时间不存在，主动发送结束事件并关闭 SSE，防止僵尸连接
                            emitter.send(SseEmitter.event()
                                    .name("progress")
                                    .data(Map.of(
                                            "taskId", taskId,
                                            "stage", "unknown",
                                            "percent", 0,
                                            "status", "failed",
                                            "message", "任务进度数据不存在，可能已完成或已失败"
                                    )));
                            emitter.complete();
                            return;
                        }
                        // 发送心跳，等待任务启动
                        emitter.send(SseEmitter.event()
                                .name("progress")
                                .data(Map.of(
                                        "taskId", taskId,
                                        "stage", "pending",
                                        "percent", 0,
                                        "status", "running",
                                        "message", "等待任务启动..."
                                )));
                    } else {
                        nullCount.set(0); // 有数据则重置计数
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
