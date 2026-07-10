package com.lingque.geo.common.progress;

import jakarta.annotation.PreDestroy;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 通用任务进度服务，支持 AI 收录抓取、网页采集等长耗时任务。
 */
@Service
public class TaskProgressService {

    private static final Logger log = LoggerFactory.getLogger(TaskProgressService.class);

    private final Map<String, ProgressState> stateMap = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

    public void start(String taskKey, String message) {
        update(taskKey, "start", 0, "running", message);
    }

    public void update(String taskKey, String stage, int percent, String status, String message) {
        stateMap.put(taskKey, new ProgressState(taskKey, stage, clamp(percent), status, message));
    }

    public void stage(String taskKey, String stage, int percent, String message) {
        update(taskKey, stage, percent, "running", message);
    }

    public void complete(String taskKey, String message) {
        update(taskKey, "complete", 100, "success", message);
        scheduleEvict(taskKey);
    }

    public void fail(String taskKey, String message) {
        update(taskKey, "failed", 0, "failed", message);
        scheduleEvict(taskKey);
    }

    public ProgressState get(String taskKey) {
        return stateMap.get(taskKey);
    }

    public void remove(String taskKey) {
        stateMap.remove(taskKey);
    }

    private void scheduleEvict(String taskKey) {
        scheduler.schedule(() -> stateMap.remove(taskKey), 10, TimeUnit.MINUTES);
    }

    private int clamp(int percent) {
        return Math.max(0, Math.min(100, percent));
    }

    @PreDestroy
    public void shutdown() {
        scheduler.shutdownNow();
    }

    public record ProgressState(
            String taskKey,
            String stage,
            int percent,
            String status,
            String message
    ) {
    }
}
