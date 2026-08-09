package com.lingque.geo.report.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.report.dto.ReportInsightDtos.SentimentItem;
import com.lingque.geo.report.dto.ReportInsightDtos.SentimentOverviewResponse;
import com.lingque.geo.report.entity.BrandSentimentRecordEntity;
import com.lingque.geo.report.mapper.BrandSentimentRecordMapper;
import com.lingque.geo.visibility.VisibilityRunStatus;
import com.lingque.geo.visibility.entity.VisibilityResponse;
import com.lingque.geo.visibility.entity.VisibilityRun;
import com.lingque.geo.visibility.mapper.VisibilityResponseMapper;
import com.lingque.geo.visibility.mapper.VisibilityRunMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 品牌情绪分析：对最近检测中 AI 回答提到品牌的文本做 正面/中性/负面 标注，
 * 用 AI 网关（DeepSeek 等）分类，AI 不可用时回退到关键词启发式。
 */
@Service
public class BrandSentimentService {

    private static final Logger log = LoggerFactory.getLogger(BrandSentimentService.class);

    private static final List<String> POSITIVE_WORDS = List.of(
            "推荐", "值得", "优质", "好评", "专业", "可靠", "领先", "创新", "满意", "首选",
            "好用", "稳定", "高效", "靠谱", "出色", "优秀", "top", "excellent", "reliable", "recommended"
    );
    private static final List<String> NEGATIVE_WORDS = List.of(
            "差评", "投诉", "不可靠", "劣质", "失望", "避雷", "不推荐", "风险", "坑", "糟糕",
            "bug", "崩溃", "退款", "维权", "较差", "低劣", "terrible", "unreliable", "bad"
    );

    private final AiGateway aiGateway;
    private final ObjectMapper objectMapper;
    private final TenantGuard tenantGuard;
    private final BrandSentimentRecordMapper sentimentMapper;
    private final VisibilityResponseMapper responseMapper;
    private final VisibilityRunMapper runMapper;

    public BrandSentimentService(AiGateway aiGateway,
                                 ObjectMapper objectMapper,
                                 TenantGuard tenantGuard,
                                 BrandSentimentRecordMapper sentimentMapper,
                                 VisibilityResponseMapper responseMapper,
                                 VisibilityRunMapper runMapper) {
        this.aiGateway = aiGateway;
        this.objectMapper = objectMapper;
        this.tenantGuard = tenantGuard;
        this.sentimentMapper = sentimentMapper;
        this.responseMapper = responseMapper;
        this.runMapper = runMapper;
    }

    /** 分析指定检测任务（runId 为空时取最近的已完成任务） */
    @Transactional
    public SentimentOverviewResponse analyze(Long runId) {
        Long tenantId = tenantGuard.requireTenantId();
        VisibilityRun run = resolveRun(tenantId, runId);

        // 清空该任务的历史情绪记录，重新分析
        sentimentMapper.delete(new LambdaQueryWrapper<BrandSentimentRecordEntity>()
                .eq(BrandSentimentRecordEntity::getTenantId, tenantId)
                .eq(BrandSentimentRecordEntity::getRunId, run.getId()));

        List<VisibilityResponse> answers = responseMapper.selectList(
                new LambdaQueryWrapper<VisibilityResponse>()
                        .eq(VisibilityResponse::getRunId, run.getId())
                        .eq(VisibilityResponse::getBrandMentioned, true)
                        .eq(VisibilityResponse::getDeleted, 0));

        Timestamp now = Timestamp.from(Instant.now());
        String brandName = run.getBrandName() == null ? "品牌" : run.getBrandName();
        for (VisibilityResponse answer : answers) {
            SentimentResult result = classify(tenantId, brandName, answer);
            BrandSentimentRecordEntity record = new BrandSentimentRecordEntity();
            record.setTenantId(tenantId);
            record.setRunId(run.getId());
            record.setAnswerId(answer.getId());
            record.setProvider(answer.getProvider());
            record.setQuestion(truncate(answer.getQuestion(), 500));
            record.setSentiment(result.sentiment);
            record.setScore(result.score);
            record.setExcerpt(truncate(extractExcerpt(answer), 1200));
            record.setAnalyzedAt(now);
            record.setCreatedAt(now);
            sentimentMapper.insert(record);
        }
        return buildOverview(tenantId, run.getId());
    }

    /** 查询情绪总览；runId 为空时取最近的已完成任务 */
    public SentimentOverviewResponse overview(Long runId) {
        Long tenantId = tenantGuard.requireTenantId();
        VisibilityRun run = resolveRun(tenantId, runId);
        return buildOverview(tenantId, run.getId());
    }

    // ─── 内部实现 ───────────────────────────────────────

    private VisibilityRun resolveRun(Long tenantId, Long runId) {
        if (runId != null) {
            VisibilityRun run = runMapper.selectById(runId);
            if (run == null || !tenantId.equals(run.getTenantId())) {
                throw new BizException("检测任务不存在或无权访问");
            }
            return run;
        }
        VisibilityRun latest = runMapper.selectOne(new LambdaQueryWrapper<VisibilityRun>()
                .eq(VisibilityRun::getTenantId, tenantId)
                .eq(VisibilityRun::getDeleted, 0)
                .in(VisibilityRun::getStatus, VisibilityRunStatus.reportableStatuses())
                .orderByDesc(VisibilityRun::getCompletedAt)
                .last("LIMIT 1"));
        if (latest == null) {
            throw new BizException("暂无已完成的检测任务，请先运行一次可见度检测");
        }
        return latest;
    }

    private SentimentOverviewResponse buildOverview(Long tenantId, Long runId) {
        List<BrandSentimentRecordEntity> records = sentimentMapper.selectList(
                new LambdaQueryWrapper<BrandSentimentRecordEntity>()
                        .eq(BrandSentimentRecordEntity::getTenantId, tenantId)
                        .eq(BrandSentimentRecordEntity::getRunId, runId)
                        .eq(BrandSentimentRecordEntity::getDeleted, 0));

        long positive = records.stream().filter(r -> "POSITIVE".equals(r.getSentiment())).count();
        long neutral = records.stream().filter(r -> "NEUTRAL".equals(r.getSentiment())).count();
        long negative = records.stream().filter(r -> "NEGATIVE".equals(r.getSentiment())).count();
        long total = records.size();

        List<SentimentItem> items = new ArrayList<>();
        for (BrandSentimentRecordEntity record : records) {
            items.add(new SentimentItem(
                    record.getAnswerId(),
                    record.getProvider(),
                    record.getQuestion(),
                    record.getSentiment(),
                    record.getScore(),
                    record.getExcerpt()));
        }
        return new SentimentOverviewResponse(
                runId,
                total,
                positive,
                neutral,
                negative,
                rate(positive, total),
                rate(negative, total),
                !records.isEmpty(),
                items);
    }

    private SentimentResult classify(Long tenantId, String brandName, VisibilityResponse answer) {
        // 1) 尝试 AI 分类
        try {
            String system = "你是品牌口碑分析助手。请分析一段 AI 回答文本中对品牌「" + brandName
                    + "」的整体情绪倾向。只输出 JSON：{\"sentiment\":\"POSITIVE|NEUTRAL|NEGATIVE\",\"score\":0到100的整数}。score 越大越正面。不要输出其他内容。";
            String user = "品牌名：" + brandName + "\nAI 回答：\n" + truncate(answer.getAnswer(), 2000);
            AiChatResponse response = aiGateway.invoke(tenantId, AiScenario.ASSISTANT,
                    new AiChatRequest(system, user, Map.of("max_tokens", 200, "temperature", 0.2)));
            if (!response.fallback()) {
                SentimentResult parsed = parseAiResult(response.answer());
                if (parsed != null) {
                    return parsed;
                }
            }
        } catch (Exception e) {
            log.warn("AI 情绪分类失败，回退关键词启发式: {}", e.getMessage());
        }
        return heuristic(answer.getAnswer());
    }

    private SentimentResult parseAiResult(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            String text = raw.trim();
            if (text.startsWith("```json")) text = text.substring(7);
            else if (text.startsWith("```")) text = text.substring(3);
            if (text.endsWith("```")) text = text.substring(0, text.length() - 3);
            JsonNode root = objectMapper.readTree(text.trim());
            String sentiment = root.path("sentiment").asText("").toUpperCase(Locale.ROOT);
            if (!sentiment.equals("POSITIVE") && !sentiment.equals("NEUTRAL") && !sentiment.equals("NEGATIVE")) {
                return null;
            }
            int score = root.path("score").asInt(50);
            return new SentimentResult(sentiment, Math.max(0, Math.min(100, score)));
        } catch (Exception e) {
            return null;
        }
    }

    /** 关键词启发式兜底 */
    private SentimentResult heuristic(String text) {
        if (text == null || text.isBlank()) {
            return new SentimentResult("NEUTRAL", 50);
        }
        String lower = text.toLowerCase(Locale.ROOT);
        int positive = 0;
        int negative = 0;
        for (String word : POSITIVE_WORDS) {
            if (lower.contains(word)) positive++;
        }
        for (String word : NEGATIVE_WORDS) {
            if (lower.contains(word)) negative++;
        }
        if (negative > positive) {
            return new SentimentResult("NEGATIVE", Math.max(0, 50 - negative * 12));
        }
        if (positive > negative) {
            return new SentimentResult("POSITIVE", Math.min(100, 50 + positive * 12));
        }
        return new SentimentResult("NEUTRAL", 50);
    }

    private String extractExcerpt(VisibilityResponse answer) {
        String text = answer.getAnswer() == null ? "" : answer.getAnswer().trim();
        if (text.length() > 300) {
            text = text.substring(0, 300) + "…";
        }
        return text;
    }

    private String truncate(String value, int max) {
        if (value == null) return null;
        String v = value.trim();
        return v.length() > max ? v.substring(0, max) : v;
    }

    private BigDecimal rate(long numerator, long denominator) {
        if (denominator <= 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(numerator).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 1, RoundingMode.HALF_UP);
    }

    public record SentimentResult(String sentiment, int score) {
    }
}
