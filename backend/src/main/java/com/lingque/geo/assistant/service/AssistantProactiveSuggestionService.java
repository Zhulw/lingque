package com.lingque.geo.assistant.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.health.service.GeoHealthScoreService;
import com.lingque.geo.visibility.entity.VisibilityRun;
import com.lingque.geo.visibility.mapper.VisibilityRunMapper;
import com.lingque.geo.visibility.VisibilityRunStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class AssistantProactiveSuggestionService {

    private final TenantGuard tenantGuard;
    private final VisibilityRunMapper visibilityRunMapper;
    private final GeoHealthScoreService healthScoreService;
    private final JdbcTemplate jdbcTemplate;

    public AssistantProactiveSuggestionService(TenantGuard tenantGuard,
                                               VisibilityRunMapper visibilityRunMapper,
                                               GeoHealthScoreService healthScoreService,
                                               JdbcTemplate jdbcTemplate) {
        this.tenantGuard = tenantGuard;
        this.visibilityRunMapper = visibilityRunMapper;
        this.healthScoreService = healthScoreService;
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Suggestion> generateProactiveSuggestions() {
        Long tenantId = tenantGuard.requireTenantId();
        List<Suggestion> suggestions = new ArrayList<>();

        try {
            checkArticleRecheck(suggestions, tenantId);
            // 闭环3：检查有可操作的内容差距
            checkOpenContentGaps(suggestions);
            // 闭环：检查自动生成的优化任务
            checkPendingOptimizerTasks(suggestions);
            checkNewVisibilityData(suggestions);
            checkVisibilityDrop(suggestions);
            checkLowHealthScore(suggestions);
            checkNoRecentMonitoring(suggestions);
            checkContentHealthIssues(suggestions);
            checkKnowledgeCompleteness(suggestions);
            checkCrawlerReportReady(suggestions);
            checkNoApiKeyConfigured(suggestions);
        } catch (Exception e) {
            // 忽略异常，继续检查其他维度
        }

        return suggestions;
    }

    public Briefing generateBriefing() {
        List<Suggestion> suggestions = generateProactiveSuggestions();
        long urgent = suggestions.stream().filter(item -> "high".equals(item.level())).count();
        long attention = suggestions.stream().filter(item -> "medium".equals(item.level())).count();
        String headline;
        String tone;
        if (urgent > 0) {
            headline = "今天优先处理 " + urgent + " 项高优先级问题";
            tone = "risk";
        } else if (attention > 0) {
            headline = "整体运行稳定，有 " + attention + " 项值得推进";
            tone = "attention";
        } else if (suggestions.isEmpty()) {
            headline = "暂未发现明显风险，建议保持持续监测";
            tone = "healthy";
        } else {
            headline = "经营状态平稳，可继续推进增长动作";
            tone = "healthy";
        }
        Suggestion focus = suggestions.stream()
            .filter(item -> "high".equals(item.level()))
            .findFirst()
            .orElse(suggestions.isEmpty() ? null : suggestions.getFirst());
        return new Briefing(headline, tone, (int) urgent, (int) attention,
            suggestions.size(), focus, OffsetDateTime.now().toString());
    }

    /**
     * 检查最近 24 小时内是否有完成的 AI 收录检测任务，提示用户查看最新报告。
     */
    private void checkCrawlerReportReady(List<Suggestion> suggestions) {
        Long tenantId = tenantGuard.requireTenantId();
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT id, name, coverage_rate, updated_at FROM crawler_task " +
                    "WHERE tenant_id = ? AND deleted = 0 AND status = 'COMPLETED' " +
                    "AND updated_at >= ? ORDER BY updated_at DESC LIMIT 1",
                    tenantId, Timestamp.valueOf(LocalDateTime.now().minusHours(24))
            );
            if (rows.isEmpty()) {
                return;
            }
            Map<String, Object> row = rows.get(0);
            Object idObj = row.get("id");
            if (idObj == null) {
                return;
            }
            String taskName = String.valueOf(row.get("name"));
            Object coverage = row.get("coverage_rate");
            String coverageText = coverage == null ? "0" : new BigDecimal(coverage.toString()).setScale(1, java.math.RoundingMode.HALF_UP).toString();
            suggestions.add(new Suggestion(
                    "crawler_report_ready",
                    "low",
                    "AI 收录检测报告已生成",
                    String.format("「%s」收录检测已完成，AI 收录覆盖率 %s%%。点击查看检测报告。",
                            taskName.length() > 24 ? taskName.substring(0, 24) + "…" : taskName,
                            coverageText),
                    "/workspace/crawler/report/" + idObj
            ));
        } catch (Exception ignored) {}
    }

    /**
     * 检查组织是否已配置 API Key（用于开放平台接入），未配置时给出引导提示。
     */
    private void checkNoApiKeyConfigured(List<Suggestion> suggestions) {
        Long tenantId = tenantGuard.requireTenantId();
        try {
            Integer keyCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM api_key WHERE tenant_id = ? AND deleted = 0 AND status = 'ACTIVE'",
                    Integer.class, tenantId
            );
            if (keyCount != null && keyCount == 0) {
                suggestions.add(new Suggestion(
                        "api_key_not_configured",
                        "low",
                        "尚未配置 API Key",
                        "组织尚未创建 API Key。如需将平台能力接入自己的系统，可前往「设置中心 → 组织设置 → API Key」创建。",
                        "/workspace/settings"
                ));
            }
        } catch (Exception ignored) {}
    }

    private void checkNewVisibilityData(List<Suggestion> suggestions) {
        Long tenantId = tenantGuard.requireTenantId();

        VisibilityRun latestRun = visibilityRunMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<VisibilityRun>()
                        .eq(VisibilityRun::getTenantId, tenantId)
                        .in(VisibilityRun::getStatus, VisibilityRunStatus.reportableStatuses())
                        .orderByDesc(VisibilityRun::getCompletedAt)
                        .last("LIMIT 1")
        );

        if (latestRun != null && latestRun.getCompletedAt() != null) {
            LocalDateTime completedTime = latestRun.getCompletedAt();
            if (completedTime.isAfter(LocalDateTime.now().minusHours(24))) {
                BigDecimal score = latestRun.getVisibilityScore() != null ? latestRun.getVisibilityScore() : BigDecimal.ZERO;
                suggestions.add(new Suggestion(
                        "new_visibility_data",
                        "low",
                        "最新可见度检测完成",
                        String.format("24 小时内完成了一次可见度检测，综合评分 %.1f 分。点击查看详细报告。", score.doubleValue()),
                        "/workspace/monitoring/runs/" + latestRun.getId()
                ));
            }
        }
    }

    private void checkVisibilityDrop(List<Suggestion> suggestions) {
        Long tenantId = tenantGuard.requireTenantId();

        List<VisibilityRun> runs = visibilityRunMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<VisibilityRun>()
                        .eq(VisibilityRun::getTenantId, tenantId)
                        .in(VisibilityRun::getStatus, VisibilityRunStatus.reportableStatuses())
                        .orderByDesc(VisibilityRun::getCompletedAt)
                        .last("LIMIT 3")
        );

        if (runs.size() >= 2) {
            VisibilityRun recent = runs.get(0);
            VisibilityRun previous = runs.get(1);

            BigDecimal recentScore = recent.getVisibilityScore() != null ? recent.getVisibilityScore() : BigDecimal.ZERO;
            BigDecimal previousScore = previous.getVisibilityScore() != null ? previous.getVisibilityScore() : BigDecimal.ZERO;

            if (previousScore.compareTo(BigDecimal.ZERO) > 0) {
                double dropPercent = ((previousScore.doubleValue() - recentScore.doubleValue()) / previousScore.doubleValue()) * 100;
                if (dropPercent >= 5) {
                    suggestions.add(new Suggestion(
                            "visibility_drop",
                            "high",
                            "检测到品牌可见度下降",
                            String.format("检测到品牌可见度下降了 %.1f%%，建议查看最新的检测报告并分析原因。", dropPercent),
                            "/workspace/monitoring/runs/" + recent.getId()
                    ));
                }
            }
        }
    }

    private void checkLowHealthScore(List<Suggestion> suggestions) {
        try {
            var healthScore = healthScoreService.getLatestScore();
            if (healthScore.totalScore() < 60) {
                suggestions.add(new Suggestion(
                        "low_health_score",
                        "medium",
                        "GEO 健康度评分偏低",
                        String.format("当前 GEO 健康度评分为 %d 分，建议从品牌知识库和内容优化入手提升。", healthScore.totalScore()),
                        "/workspace/dashboard"
                ));
            }
        } catch (Exception e) {
            // 健康度评分可能还未计算
        }
    }

    private void checkNoRecentMonitoring(List<Suggestion> suggestions) {
        Long tenantId = tenantGuard.requireTenantId();

        VisibilityRun recentRun = visibilityRunMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<VisibilityRun>()
                        .eq(VisibilityRun::getTenantId, tenantId)
                        .in(VisibilityRun::getStatus, VisibilityRunStatus.reportableStatuses())
                        .orderByDesc(VisibilityRun::getCompletedAt)
                        .last("LIMIT 1")
        );

        if (recentRun != null) {
            LocalDateTime completedAt = recentRun.getCompletedAt();
            if (completedAt != null) {
                LocalDateTime completedTime = completedAt;
                LocalDateTime threeDaysAgo = LocalDateTime.now().minusDays(3);
                if (completedTime.isBefore(threeDaysAgo)) {
                    suggestions.add(new Suggestion(
                            "no_recent_monitoring",
                            "low",
                            "建议进行品牌可见度检测",
                            "距离上次检测已超过 3 天，建议重新进行一次品牌可见度检测以获取最新数据。",
                            "/workspace/monitoring"
                    ));
                }
            }
        } else {
            suggestions.add(new Suggestion(
                    "no_monitoring_history",
                    "medium",
                    "建议首次品牌可见度检测",
                    "您还未进行过品牌可见度检测，建议先进行一次全面检测，了解品牌在 AI 搜索中的表现。",
                    "/workspace/monitoring"
            ));
        }
    }

    private void checkContentHealthIssues(List<Suggestion> suggestions) {
        Long tenantId = tenantGuard.requireTenantId();

        try {
            Integer lowScoreCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM article WHERE tenant_id = ? AND deleted = 0 AND health_score IS NOT NULL AND health_score < 60",
                    Integer.class, tenantId
            );

            if (lowScoreCount != null && lowScoreCount > 0) {
                suggestions.add(new Suggestion(
                        "content_health_issues",
                        "medium",
                        "存在低健康度内容",
                        String.format("检测到 %d 篇文章健康度评分低于 60 分，建议进行优化。", lowScoreCount),
                        "/workspace/content-health"
                ));
            }
        } catch (Exception e) {
            // 表可能不存在
        }
    }

    private void checkKnowledgeCompleteness(List<Suggestion> suggestions) {
        Long tenantId = tenantGuard.requireTenantId();

        try {
            Integer knowledgeCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM brand_knowledge_item WHERE tenant_id = ? AND deleted = 0 AND status = 'active'",
                    Integer.class, tenantId
            );

            if (knowledgeCount != null && knowledgeCount < 10) {
                suggestions.add(new Suggestion(
                        "knowledge_incomplete",
                        "low",
                        "品牌知识库内容较少",
                        String.format("当前品牌知识库只有 %d 条知识，建议补充更多品牌信息以提升 AI 可见度。", knowledgeCount),
                        "/workspace/brand"
                ));
            }
        } catch (Exception e) {
            // 表可能不存在
        }
    }

    /**
     * 闭环1：检查是否有系统自动创建但尚未处理的优化任务。
     * 引导用户进入优化工作区查看并执行建议。
     */
    private void checkPendingOptimizerTasks(List<Suggestion> suggestions) {
        Long tenantId = tenantGuard.requireTenantId();
        try {
            Integer pendingCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM optimizer_task WHERE tenant_id = ? AND deleted = 0 AND status IN ('PENDING','RUNNING')",
                    Integer.class, tenantId);

            if (pendingCount != null && pendingCount > 0) {
                suggestions.add(new Suggestion(
                        "pending_optimizer_tasks",
                        "high",
                        "有优化任务待处理",
                        String.format("系统已自动生成 %d 个优化任务，包含来自可见度监测、竞品分析等模块的具体建议。",
                                pendingCount),
                        "/workspace/optimizer"
                ));
            }
        } catch (Exception ignored) {}
    }

    /**
     * 闭环3：检查竞品差距分析中是否有 HIGH 严重度的未处理差距。
     * 引导用户查看差距报告并生成针对性内容。
     */
    private void checkOpenContentGaps(List<Suggestion> suggestions) {
        Long tenantId = tenantGuard.requireTenantId();
        try {
            Integer highGaps = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM competitor_content_gap WHERE tenant_id = ? " +
                    "AND deleted = 0 AND status = 'OPEN' AND severity = 'HIGH'",
                    Integer.class, tenantId);

            if (highGaps != null && highGaps > 0) {
                suggestions.add(new Suggestion(
                        "high_content_gaps",
                        "high",
                        "发现重要内容差距",
                        String.format("竞品分析发现 %d 个高严重度的内容差距，部分已自动生成内容草稿，可前往内容中心查看。",
                                highGaps),
                        "/workspace/competitor"
                ));
            }
        } catch (Exception ignored) {}
    }

    public record Suggestion(String type, String level, String title, String description, String actionUrl) {}

    public record Briefing(String headline, String tone, int urgentCount, int attentionCount,
                           int actionCount, Suggestion focus, String generatedAt) {}

    private void checkPrivateOperations(List<Suggestion> suggestions, Long tenantId) {
        // 私域运营模块已下线，保留空实现以便后续复用
    }

    private void checkAcquisitionReadiness(List<Suggestion> suggestions, Long tenantId) {
        // 获客模块已下线，保留空实现
    }

    private void checkSupportTickets(List<Suggestion> suggestions, Long tenantId) {
        // 客户工单已下线，保留空实现
    }

    private void checkArticleRecheck(List<Suggestion> suggestions, Long tenantId) {
        try {
            List<Map<String,Object>> rows = jdbcTemplate.queryForList("""
                SELECT article_id,overall_score FROM article_recheck_run
                WHERE tenant_id=? AND deleted=0 AND status='completed'
                ORDER BY finished_at DESC NULLS LAST LIMIT 1
                """, tenantId);
            if (!rows.isEmpty() && rows.getFirst().get("overall_score") instanceof Number score && score.doubleValue() < 60) {
                suggestions.add(new Suggestion("recheck_low", "medium", "发布后回测得分偏低",
                    String.format("最近一次文章回测仅 %.1f 分，建议根据引用与风险诊断继续优化。", score.doubleValue()),
                    "/workspace/records"));
            }
        } catch (Exception ignored) {}
    }

    /**
     * 飞轮引擎：保留空实现以便后续复用
     */
    private void checkFlywheelHealthLow(List<Suggestion> suggestions) {
        // 飞轮引擎已下线
    }

    /**
     * 飞轮引擎：保留空实现以便后续复用
     */
    private void checkFlywheelStalled(List<Suggestion> suggestions) {
        // 飞轮引擎已下线
    }
}
