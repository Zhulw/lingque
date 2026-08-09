package com.lingque.geo.content.generation.service;

import com.lingque.geo.content.generation.entity.AiGenerationRecordEntity;
import com.lingque.geo.content.generation.mapper.AiGenerationRecordMapper;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

@Service
public class ContentGenerationProgressService {

    public record ProgressState(
            String recordId,
            String stage,
            int percent,
            String status,
            String message,
            long updatedAt
    ) {
    }

    private final AiGenerationRecordMapper generationRecordMapper;
    private final Map<String, ProgressState> stateMap = new ConcurrentHashMap<>();
    private final ScheduledExecutorService heartbeatExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "content-generation-heartbeat");
        thread.setDaemon(true);
        return thread;
    });

    public ContentGenerationProgressService(AiGenerationRecordMapper generationRecordMapper) {
        this.generationRecordMapper = generationRecordMapper;
    }

    public void start(String recordId) {
        update(recordId, "analyze_requirements", 10, "running", "分析创作需求");
    }

    public void retrieveKnowledge(String recordId) {
        update(recordId, "retrieve_knowledge", 30, "running", "检索品牌知识上下文");
    }

    public void generateOutline(String recordId) {
        update(recordId, "generate_outline", 50, "running", "生成内容大纲与结构");
    }

    public void generateBody(String recordId) {
        update(recordId, "generate_body", 70, "running", "生成正文内容");
    }

    public void generateImages(String recordId) {
        update(recordId, "generate_images", 85, "running", "正在生成文章配图");
    }

    public void score(String recordId) {
        update(recordId, "score", 90, "running", "质量评分与风控检查");
    }

    public void complete(String recordId) {
        update(recordId, "completed", 100, "success", "生成完成");
    }

    public void fail(String recordId, String message) {
        update(recordId, "failed", 0, "failed", message);
    }

    public ProgressState get(String recordId) {
        return stateMap.get(recordId);
    }

    /**
     * 在模型调用或图片生成等阻塞阶段持续刷新数据库心跳，供超时恢复任务区分
     * “仍在运行”与“进程重启后遗留的僵尸任务”。
     */
    public Heartbeat startHeartbeat(String recordId) {
        ScheduledFuture<?> future = heartbeatExecutor.scheduleAtFixedRate(
                () -> touch(recordId), 10, 10, TimeUnit.SECONDS);
        return new Heartbeat(future);
    }

    private void touch(String recordId) {
        try {
            AiGenerationRecordEntity record = new AiGenerationRecordEntity();
            record.setId(Long.valueOf(recordId));
            record.setUpdatedAt(LocalDateTime.now());
            generationRecordMapper.updateById(record);
        } catch (Exception ignored) {
            // 心跳失败不应中断正在进行的模型调用；恢复调度器会处理最终状态。
        }
    }

    @PreDestroy
    public void shutdown() {
        heartbeatExecutor.shutdownNow();
    }

    public static final class Heartbeat implements AutoCloseable {
        private final ScheduledFuture<?> future;

        private Heartbeat(ScheduledFuture<?> future) {
            this.future = future;
        }

        @Override
        public void close() {
            future.cancel(false);
        }
    }

    private void update(String recordId, String stage, int percent, String status, String message) {
        ProgressState state = new ProgressState(recordId, stage, clamp(percent), status, message, System.currentTimeMillis());
        stateMap.put(recordId, state);

        try {
            AiGenerationRecordEntity record = new AiGenerationRecordEntity();
            record.setId(Long.valueOf(recordId));
            record.setProgress(state.percent());
            record.setProgressStage(stage);
            record.setUpdatedAt(LocalDateTime.now());
            generationRecordMapper.updateById(record);
        } catch (Exception ignored) {
        }
    }

    private int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }
}
