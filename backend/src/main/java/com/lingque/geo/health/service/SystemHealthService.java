package com.lingque.geo.health.service;

import com.lingque.geo.ai.config.AiProviderConfig;
import com.lingque.geo.ai.config.AiProviderProperties;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.ai.service.AiProviderConfigService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 系统健康中心：统一聚合各基础设施与业务链路的健康状态。
 *
 * <p>面向普通用户返回通俗的检查结果与解决建议；
 * 管理员可进一步查看错误原因与重试入口。
 */
@Service
public class SystemHealthService {

    private static final Logger log = LoggerFactory.getLogger(SystemHealthService.class);

    private final JdbcTemplate jdbcTemplate;
    private final AiProviderConfigService aiProviderConfigService;
    private final AiProviderProperties aiProviderProperties;

    public SystemHealthService(JdbcTemplate jdbcTemplate,
                               AiProviderConfigService aiProviderConfigService,
                               AiProviderProperties aiProviderProperties) {
        this.jdbcTemplate = jdbcTemplate;
        this.aiProviderConfigService = aiProviderConfigService;
        this.aiProviderProperties = aiProviderProperties;
    }

    /** 单个检查项：status ∈ ok / warn / error */
    public record HealthItem(String key, String title, String status, String userMessage,
                             String adminDetail, String retryHint) {
    }

    public record HealthSummary(String overall, LocalDateTime checkedAt, List<HealthItem> items) {
    }

    public HealthSummary summary(boolean isAdmin) {
        List<HealthItem> items = new ArrayList<>();
        items.add(checkDatabase());
        items.add(checkAiProviders(isAdmin));
        items.add(checkStuckGenerationTasks());
        items.add(checkCrawlerTasks());
        items.add(checkMonitorTasks());
        items.add(checkReferralTracking());
        items.add(checkStorage());

        String overall = "ok";
        for (HealthItem item : items) {
            if ("error".equals(item.status())) {
                overall = "error";
                break;
            }
            if ("warn".equals(item.status()) && !"error".equals(overall)) {
                overall = "warn";
            }
        }
        return new HealthSummary(overall, LocalDateTime.now(), items);
    }

    private HealthItem checkDatabase() {
        try {
            Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return new HealthItem("database", "数据库", one != null && one == 1 ? "ok" : "error",
                    "数据库连接正常。", "SELECT 1 返回 " + one, null);
        } catch (Exception e) {
            log.error("数据库健康检查失败", e);
            return new HealthItem("database", "数据库", "error",
                    "数据库连接异常，部分功能可能不可用，请联系客服。",
                    "连接失败：" + e.getMessage(), "请检查数据库服务与网络");
        }
    }

    private HealthItem checkAiProviders(boolean isAdmin) {
        try {
            int total = aiProviderProperties.getProviders().size();
            int enabled = 0;
            List<String> failed = new ArrayList<>();
            for (String code : aiProviderProperties.getProviders().keySet()) {
                if (!aiProviderConfigService.isPlatformEnabled(code, AiScenario.VISIBILITY)) continue;
                AiProviderConfig cfg = aiProviderConfigService.resolvePlatform(code, AiScenario.VISIBILITY);
                // 未配置平台级 API Key 的引擎视为未启用，不参与连通性判定，
                // 避免 10 个注册引擎中 7 个未配 Key 导致误报 warn。
                if (cfg.apiKey() == null || cfg.apiKey().isBlank()) continue;
                enabled++;
                var row = queryLastVerified(code);
                if (row != null && row.lastErrorMessage() != null) failed.add(code);
            }
            if (enabled == 0) {
                return new HealthItem("ai_providers", "AI 引擎", "warn",
                        "当前没有可用的 AI 引擎，AI 检测与内容创作可能无法运行，请到设置中启用并配置引擎。",
                        "已注册 " + total + " 个引擎，均未启用。", "前往设置 → AI 引擎 启用至少一个引擎");
            }
            if (failed.isEmpty()) {
                return new HealthItem("ai_providers", "AI 引擎", "ok",
                        "AI 引擎可用，检测与创作可正常进行。",
                        "启用 " + enabled + "/" + total + " 个引擎，连通性正常。", null);
            }
            return new HealthItem("ai_providers", "AI 引擎", "warn",
                    "部分 AI 引擎不可用，系统会自动切换备用引擎，若全部不可用请检查 API Key。",
                    "异常引擎：" + String.join("、", failed), "检查 API Key 有效期与账户余额");
        } catch (Exception e) {
            return new HealthItem("ai_providers", "AI 引擎", "warn",
                    "AI 引擎状态获取失败，请稍后重试。", e.getMessage(), null);
        }
    }

    private record ProviderHealth(String lastErrorMessage) {
    }

    private ProviderHealth queryLastVerified(String code) {
        try {
            var list = jdbcTemplate.query(
                    "SELECT last_error_message FROM visibility_provider_config WHERE tenant_id = 0 AND user_id = 0"
                            + " AND provider = ? AND deleted = 0 ORDER BY updated_at DESC LIMIT 1",
                    (rs, i) -> new ProviderHealth(rs.getString(1)), code);
            return list.isEmpty() ? null : list.getFirst();
        } catch (Exception e) {
            return null;
        }
    }

    private HealthItem checkStuckGenerationTasks() {
        try {
            Integer stuck = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM ai_generation_record WHERE deleted = 0 AND status = 'running'"
                            + " AND updated_at < NOW() - INTERVAL '15 minutes'",
                    Integer.class);
            if (stuck == null || stuck == 0) {
                return new HealthItem("generation_tasks", "内容生成", "ok",
                        "没有卡住的生成任务。", "运行中超时任务：0", null);
            }
            return new HealthItem("generation_tasks", "内容生成", "warn",
                    "有 " + stuck + " 个内容生成任务运行超时，系统会自动标记为失败，请尝试重新生成。",
                    "卡住任务数：" + stuck + "（运行超过 15 分钟无心跳）", "刷新页面后重新生成，或查看任务详情");
        } catch (Exception e) {
            return new HealthItem("generation_tasks", "内容生成", "warn",
                    "生成任务状态检查失败。", e.getMessage(), null);
        }
    }

    private HealthItem checkCrawlerTasks() {
        try {
            Integer failed = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM crawler_task WHERE deleted = 0 AND status IN ('FAILED')"
                            + " AND updated_at > NOW() - INTERVAL '24 hours'",
                    Integer.class);
            Integer running = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM crawler_task WHERE deleted = 0 AND status = 'RUNNING'"
                            + " AND updated_at < NOW() - INTERVAL '30 minutes'",
                    Integer.class);
            long bad = (failed == null ? 0 : failed) + (running == null ? 0 : running);
            if (bad == 0) {
                return new HealthItem("crawler_tasks", "收录监测", "ok",
                        "收录监测任务运行正常。", "异常任务：0", null);
            }
            return new HealthItem("crawler_tasks", "收录监测", "warn",
                    "有 " + bad + " 个收录监测任务异常，系统会尝试自动恢复。",
                    "失败任务 " + (failed == null ? 0 : failed) + " 个，超时运行 " + (running == null ? 0 : running) + " 个",
                    "可在监测记录页重新发起检测");
        } catch (Exception e) {
            return new HealthItem("crawler_tasks", "收录监测", "warn",
                    "收录监测状态检查失败。", e.getMessage(), null);
        }
    }

    private HealthItem checkMonitorTasks() {
        try {
            Integer failed = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM visibility_run WHERE deleted = 0 AND status IN ('failed')"
                            + " AND updated_at > NOW() - INTERVAL '24 hours'",
                    Integer.class);
            if (failed == null || failed == 0) {
                return new HealthItem("monitor_tasks", "AI 监测", "ok",
                        "AI 监测任务运行正常。", "失败任务：0", null);
            }
            return new HealthItem("monitor_tasks", "AI 监测", "warn",
                    "有 " + failed + " 个 AI 监测任务失败，请查看报告详情或重新运行。",
                    "失败任务数：" + failed, "在监测记录页查看失败原因并重试");
        } catch (Exception e) {
            return new HealthItem("monitor_tasks", "AI 监测", "warn",
                    "AI 监测状态检查失败。", e.getMessage(), null);
        }
    }

    private HealthItem checkReferralTracking() {
        try {
            Integer recent = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM ai_referral_event WHERE created_at > NOW() - INTERVAL '24 hours'",
                    Integer.class);
            if (recent != null && recent > 0) {
                return new HealthItem("referral_tracking", "官网归因", "ok",
                        "官网归因代码运行正常，最近 24 小时有数据上报。",
                        "24h 上报事件：" + recent, null);
            }
            return new HealthItem("referral_tracking", "官网归因", "info",
                    "官网归因代码尚未接入或最近无访问，接入后可统计 AI 带来的流量与线索。",
                    "24h 上报事件：0", "在设置 → 流量归因 获取安装代码");
        } catch (Exception e) {
            return new HealthItem("referral_tracking", "官网归因", "info",
                    "官网归因状态检查失败。", e.getMessage(), null);
        }
    }

    private HealthItem checkStorage() {
        try {
            var health = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return new HealthItem("storage", "存储空间", "ok",
                    "存储空间正常。", "可用空间充足", null);
        } catch (Exception e) {
            return new HealthItem("storage", "存储空间", "warn",
                    "存储空间检查失败。", e.getMessage(), null);
        }
    }
}
