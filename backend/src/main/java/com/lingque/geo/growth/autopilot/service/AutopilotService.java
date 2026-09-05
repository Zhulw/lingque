package com.lingque.geo.growth.autopilot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lingque.geo.growth.autopilot.dto.AutopilotDtos.AutopilotDashboardResponse;
import com.lingque.geo.growth.autopilot.dto.AutopilotDtos.AutopilotScanResponse;
import com.lingque.geo.growth.autopilot.dto.AutopilotDtos.AutopilotTaskItem;
import com.lingque.geo.growth.autopilot.entity.AutopilotTaskEntity;
import com.lingque.geo.growth.autopilot.mapper.AutopilotTaskMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.keyword.entity.KeywordEntity;
import com.lingque.geo.keyword.mapper.KeywordMapper;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 运营智能体：定期自动扫描租户数据，生成可执行优化任务（GEO Autopilot），
 * 支持确认、执行、取消的闭环，并记录每次执行结果。
 */
@Service
public class AutopilotService {

    private static final Logger log = LoggerFactory.getLogger(AutopilotService.class);

    private final AutopilotTaskMapper taskMapper;
    private final KeywordMapper keywordMapper;
    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;

    public AutopilotService(AutopilotTaskMapper taskMapper,
                            KeywordMapper keywordMapper,
                            JdbcTemplate jdbcTemplate,
                            TenantGuard tenantGuard) {
        this.taskMapper = taskMapper;
        this.keywordMapper = keywordMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
    }

    // ─── 任务生命周期 ──────────────────────────────────

    /** 列表查询（分页） */
    public PageResponse<AutopilotTaskItem> list(String status, String category, long pageNo, long pageSize) {
        Long tenantId = tenantGuard.requireTenantId();
        LambdaQueryWrapper<AutopilotTaskEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AutopilotTaskEntity::getTenantId, tenantId);
        wrapper.eq(AutopilotTaskEntity::getDeleted, 0);
        if (StringUtils.hasText(status)) wrapper.eq(AutopilotTaskEntity::getStatus, status);
        if (StringUtils.hasText(category)) wrapper.eq(AutopilotTaskEntity::getCategory, category);
        wrapper.orderByDesc(AutopilotTaskEntity::getCreatedAt);
        Page<AutopilotTaskEntity> result = taskMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        List<AutopilotTaskItem> items = result.getRecords().stream().map(this::toItem).toList();
        return PageResponse.of(result.getCurrent(), result.getSize(), result.getTotal(), items);
    }

    /** 仪表盘统计 + 待办任务 */
    public AutopilotDashboardResponse dashboard() {
        Long tenantId = tenantGuard.requireTenantId();
        int pending = countByStatus(tenantId, "pending");
        int confirmed = countByStatus(tenantId, "confirmed");
        int executed = countByStatus(tenantId, "executed");
        int cancelled = countByStatus(tenantId, "cancelled");

        List<AutopilotTaskEntity> active = taskMapper.selectList(new LambdaQueryWrapper<AutopilotTaskEntity>()
                .eq(AutopilotTaskEntity::getTenantId, tenantId)
                .eq(AutopilotTaskEntity::getDeleted, 0)
                .in(AutopilotTaskEntity::getStatus, List.of("pending", "confirmed"))
                .orderByDesc(AutopilotTaskEntity::getCreatedAt)
                .last("LIMIT 30"));
        return new AutopilotDashboardResponse(pending, confirmed, executed, cancelled,
                active.stream().map(this::toItem).toList());
    }

    /** 确认任务：pending → confirmed */
    @Transactional
    public AutopilotTaskItem confirm(Long taskId) {
        Long tenantId = tenantGuard.requireTenantId();
        AutopilotTaskEntity entity = load(tenantId, taskId);
        if (!"pending".equals(entity.getStatus())) {
            throw new BizException("仅待处理任务可以确认");
        }
        entity.setStatus("confirmed");
        entity.setUpdatedAt(Timestamp.from(Instant.now()));
        taskMapper.updateById(entity);
        return toItem(entity);
    }

    /** 执行任务：confirmed/pending → executed，按动作类型执行并记录结果 */
    @Transactional
    public AutopilotTaskItem execute(Long taskId) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        AutopilotTaskEntity entity = load(tenantId, taskId);
        if (!"confirmed".equals(entity.getStatus()) && !"pending".equals(entity.getStatus())) {
            throw new BizException("仅待处理或已确认任务可以执行");
        }
        String result = executeAction(tenantId, userId, entity);
        entity.setStatus("executed");
        entity.setExecutedAt(Timestamp.from(Instant.now()));
        entity.setExecutedBy(userId);
        entity.setResultSummary(result);
        entity.setUpdatedAt(Timestamp.from(Instant.now()));
        taskMapper.updateById(entity);
        return toItem(entity);
    }

    /** 取消任务：pending/confirmed → cancelled */
    @Transactional
    public AutopilotTaskItem cancel(Long taskId) {
        Long tenantId = tenantGuard.requireTenantId();
        AutopilotTaskEntity entity = load(tenantId, taskId);
        if (!"pending".equals(entity.getStatus()) && !"confirmed".equals(entity.getStatus())) {
            throw new BizException("仅待处理或已确认任务可以取消");
        }
        entity.setStatus("cancelled");
        entity.setUpdatedAt(Timestamp.from(Instant.now()));
        taskMapper.updateById(entity);
        return toItem(entity);
    }

    // ─── 自动扫描 ──────────────────────────────────────

    /** 扫描并生成优化任务（供调度器与手动触发调用） */
    public AutopilotScanResponse scanAndGenerate(Long tenantId, Long userId) {
        List<Candidate> candidates = scanCandidates(tenantId);
        int created = 0;
        int skipped = 0;
        Timestamp now = Timestamp.from(Instant.now());
        for (Candidate candidate : candidates) {
            if (existsActive(tenantId, candidate.title())) {
                skipped++;
                continue;
            }
            AutopilotTaskEntity entity = new AutopilotTaskEntity();
            entity.setTenantId(tenantId);
            entity.setSource("AUTO_SCAN");
            entity.setCategory(candidate.category());
            entity.setPriority(candidate.priority());
            entity.setTitle(candidate.title());
            entity.setDescription(candidate.description());
            entity.setActionType(candidate.actionType());
            entity.setActionParams(null);
            entity.setActionUrl(candidate.actionUrl());
            entity.setStatus("pending");
            entity.setScore(candidate.score());
            entity.setCreatedBy(userId);
            entity.setDeleted(0);
            entity.setCreatedAt(now);
            entity.setUpdatedAt(now);
            try {
                taskMapper.insert(entity);
                created++;
            } catch (Exception e) {
                // A single malformed or temporarily unavailable recommendation must not make
                // the whole operations scan unusable. Do not log the title/description because
                // they may contain tenant business data.
                skipped++;
                log.warn("Autopilot candidate insert skipped: tenantId={}, category={}, actionType={}, cause={}",
                        tenantId, candidate.category(), candidate.actionType(), e.getClass().getSimpleName());
            }
        }
        return new AutopilotScanResponse(candidates.size(), created, skipped);
    }

    /** 手动扫描（当前登录用户） */
    public AutopilotScanResponse scan() {
        return scanAndGenerate(tenantGuard.requireTenantId(), tenantGuard.requireUserId());
    }

    // ─── 扫描规则 ──────────────────────────────────────

    private List<Candidate> scanCandidates(Long tenantId) {
        List<Candidate> candidates = new ArrayList<>();

        // 1. 品牌档案缺失
        if (count("SELECT COUNT(*) FROM brand_profile WHERE tenant_id = ? AND deleted = 0", tenantId) == 0) {
            candidates.add(new Candidate("onboarding", "high", "完善品牌档案，让 AI 更准确认识品牌",
                    "尚未创建品牌档案，这是所有 GEO 优化的基础。",
                    "OPEN_PAGE", "/workspace/brand?section=profile", 95));
        }
        // 2. 无基准检测
        if (count("SELECT COUNT(*) FROM visibility_run WHERE tenant_id = ? AND deleted = 0 AND status IN ('completed','partial_failed')", tenantId) == 0) {
            candidates.add(new Candidate("measurement", "high", "运行首轮 AI 可见度基准检测",
                    "当前还没有已完成检测，无法评估品牌在 AI 引擎中的基线表现。",
                    "RUN_DETECTION", "/workspace/monitoring/runs", 100));
        } else {
            // 3. 最近检测得分偏低 → 内容优化
            Map<String, Object> latest = queryMap("""
                    SELECT visibility_score FROM visibility_run
                    WHERE tenant_id = ? AND deleted = 0 AND status IN ('completed','partial_failed')
                    ORDER BY completed_at DESC LIMIT 1
                    """, tenantId);
            if (latest != null && latest.get("visibility_score") != null) {
                BigDecimal score = decimal(latest.get("visibility_score"));
                if (score.compareTo(new BigDecimal("50")) < 0) {
                    candidates.add(new Candidate("visibility", "high", "可见度得分偏低（" + score.stripTrailingZeros().toPlainString() + "%），启动内容补位",
                            "最近一次检测得分较低，建议针对缺席问题生成对位内容。",
                            "CREATE_ARTICLE", articleCreationUrl("AI 可见度提升方案",
                            "请结合品牌事实与最近监测缺口，创作一篇能够直接回答用户问题、包含权威证据与 FAQ 的 GEO 优化文章。"), 90));
                }
            }
        }
        // 4. 问题缺席缺口（Prompt 缺口）
        List<Map<String, Object>> gaps = queryList("""
                SELECT question, COUNT(*) AS total,
                       COUNT(*) FILTER (WHERE NOT brand_mentioned) AS missing
                FROM visibility_response
                WHERE tenant_id = ? AND deleted = 0 AND status = 'success'
                GROUP BY question
                HAVING COUNT(*) FILTER (WHERE NOT brand_mentioned) >= COUNT(*) * 0.5
                ORDER BY missing DESC
                LIMIT 3
                """, tenantId);
        if (!gaps.isEmpty()) {
            Map<String, Object> top = gaps.getFirst();
            String question = string(top.get("question"));
            candidates.add(new Candidate("visibility", "high", "补齐高缺席问题：「" + abbreviate(question, 30) + "」",
                    "该问题在 " + top.get("missing") + "/" + top.get("total") + " 次回答中未提及品牌，建议创建对位内容。",
                    "CREATE_ARTICLE", articleCreationUrl(question,
                    "请围绕用户问题“" + question + "”创作一篇适合官网知识库发布的文章。直接给出可信答案，结合品牌知识库事实、案例和数据，包含清晰小标题、FAQ、Schema 建议与行动引导。"), 88));
        }
        // 5. 品牌主张缺少权威来源
        long claimRisks = count("""
                SELECT COUNT(*) FROM visibility_response r
                WHERE r.tenant_id = ? AND r.deleted = 0 AND r.status = 'success' AND r.brand_mentioned = TRUE
                  AND NOT EXISTS (SELECT 1 FROM visibility_source s WHERE s.response_id = r.id AND s.deleted = 0 AND s.is_owned = TRUE)
                """, tenantId);
        if (claimRisks > 0) {
            candidates.add(new Candidate("reputation", "medium", "核验 AI 中的品牌主张（" + claimRisks + " 条缺自有来源）",
                    "部分回答提及品牌但缺少自有权威来源，建议补充可引用的事实页面。",
                    "OPEN_PAGE", "/workspace/action-center#citations", 80));
        }
        // 6. 技术审计缺失
        if (count("SELECT COUNT(*) FROM geo_technical_audit WHERE tenant_id = ?", tenantId) == 0) {
            candidates.add(new Candidate("technical", "medium", "完成技术 GEO 审计",
                    "尚未检查官网对 AI Agent 的可访问性与结构化数据情况。",
                    "OPEN_PAGE", "/workspace/action-center#audit", 75));
        }
        // 7. 品牌情绪负面
        long negativeSentiment = count("""
                SELECT COUNT(*) FROM brand_sentiment_record
                WHERE tenant_id = ? AND deleted = 0 AND sentiment = 'NEGATIVE'
                """, tenantId);
        if (negativeSentiment > 0) {
            candidates.add(new Candidate("reputation", "high", "存在 " + negativeSentiment + " 条负面情绪回答，建议排查口碑风险",
                    "品牌情绪分析发现负面回答，建议查看明细并补充正面事实素材。",
                    "OPEN_PAGE", "/workspace/monitoring/runs", 85));
        }
        return candidates;
    }

    // ─── 执行动作 ──────────────────────────────────────

    private String executeAction(Long tenantId, Long userId, AutopilotTaskEntity task) {
        String actionType = task.getActionType();
        if ("CREATE_KEYWORD".equals(actionType) && StringUtils.hasText(task.getActionParams())) {
            String word = task.getActionParams().trim();
            Long exists = keywordMapper.selectCount(new LambdaQueryWrapper<KeywordEntity>()
                    .eq(KeywordEntity::getTenantId, tenantId)
                    .eq(KeywordEntity::getWord, word)
                    .eq(KeywordEntity::getDeleted, 0));
            if (exists != null && exists > 0) {
                return "关键词「" + word + "」已存在，无需重复添加";
            }
            KeywordEntity entity = new KeywordEntity();
            entity.tenantId = tenantId;
            entity.word = word;
            entity.category = "autopilot";
            entity.status = "ACTIVE";
            entity.deleted = 0;
            keywordMapper.insert(entity);
            return "已自动添加关键词「" + word + "」";
        }
        if ("RUN_DETECTION".equals(actionType)) {
            return "检测任务创建入口已就绪，请在检测任务页发起一轮检测以获取最新基线";
        }
        if ("CREATE_ARTICLE".equals(actionType)) {
            return "已将监测缺口转为创作任务，并预填主题与生成提示词";
        }
        return "任务已执行，可前往对应功能页查看详情";
    }

    // ─── 辅助 ──────────────────────────────────────────

    private boolean existsActive(Long tenantId, String title) {
        Long count = taskMapper.selectCount(new LambdaQueryWrapper<AutopilotTaskEntity>()
                .eq(AutopilotTaskEntity::getTenantId, tenantId)
                .eq(AutopilotTaskEntity::getDeleted, 0)
                .in(AutopilotTaskEntity::getStatus, List.of("pending", "confirmed"))
                .eq(AutopilotTaskEntity::getTitle, title));
        return count != null && count > 0;
    }

    private int countByStatus(Long tenantId, String status) {
        Long count = taskMapper.selectCount(new LambdaQueryWrapper<AutopilotTaskEntity>()
                .eq(AutopilotTaskEntity::getTenantId, tenantId)
                .eq(AutopilotTaskEntity::getDeleted, 0)
                .eq(AutopilotTaskEntity::getStatus, status));
        return count == null ? 0 : count.intValue();
    }

    private AutopilotTaskEntity load(Long tenantId, Long taskId) {
        AutopilotTaskEntity entity = taskMapper.selectOne(new LambdaQueryWrapper<AutopilotTaskEntity>()
                .eq(AutopilotTaskEntity::getId, taskId)
                .eq(AutopilotTaskEntity::getTenantId, tenantId)
                .eq(AutopilotTaskEntity::getDeleted, 0));
        if (entity == null) {
            throw new BizException("任务不存在或无权访问");
        }
        return entity;
    }

    private AutopilotTaskItem toItem(AutopilotTaskEntity entity) {
        return new AutopilotTaskItem(
                entity.getId(),
                entity.getSource(),
                entity.getCategory(),
                entity.getPriority(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getActionType(),
                entity.getActionUrl(),
                entity.getStatus(),
                entity.getScore(),
                entity.getCreatedAt() == null ? null : entity.getCreatedAt().toLocalDateTime().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")),
                entity.getExecutedAt() == null ? null : entity.getExecutedAt().toLocalDateTime().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")),
                entity.getResultSummary());
    }

    private long count(String sql, Long tenantId) {
        try {
            Long result = jdbcTemplate.queryForObject(sql, Long.class, tenantId);
            return result == null ? 0 : result;
        } catch (Exception e) {
            return 0L;
        }
    }

    private Map<String, Object> queryMap(String sql, Long tenantId) {
        try {
            return jdbcTemplate.queryForMap(sql, tenantId);
        } catch (Exception e) {
            return null;
        }
    }

    private List<Map<String, Object>> queryList(String sql, Long tenantId) {
        try {
            return jdbcTemplate.queryForList(sql, tenantId);
        } catch (Exception e) {
            log.warn("Autopilot scan rule skipped because its data source is unavailable: tenantId={}, cause={}",
                    tenantId, e.getClass().getSimpleName());
            return List.of();
        }
    }

    private BigDecimal decimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal decimal) return decimal;
        if (value instanceof Number number) return BigDecimal.valueOf(number.doubleValue());
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return BigDecimal.ZERO;
        }
    }

    private String string(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String abbreviate(String value, int max) {
        if (value == null || value.length() <= max) return value;
        return value.substring(0, max) + "…";
    }

    private String articleCreationUrl(String topic, String prompt) {
        return "/workspace/articles?action=create_from_report&sourceType=AUTOPILOT&topic="
                + URLEncoder.encode(topic, StandardCharsets.UTF_8)
                + "&prompt=" + URLEncoder.encode(prompt, StandardCharsets.UTF_8);
    }

    public record Candidate(String category, String priority, String title, String description,
                            String actionType, String actionUrl, int score) {
    }
}
