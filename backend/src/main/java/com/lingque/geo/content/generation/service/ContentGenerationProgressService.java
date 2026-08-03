package com.lingque.geo.content.generation.service;

import com.lingque.geo.content.generation.entity.AiGenerationRecordEntity;
import com.lingque.geo.content.generation.mapper.AiGenerationRecordMapper;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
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
