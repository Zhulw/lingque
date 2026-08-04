package com.lingque.geo.monitoring.plan.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.crawler.dto.CrawlerTaskCreateRequest;
import com.lingque.geo.crawler.dto.CrawlerTaskResponse;
import com.lingque.geo.crawler.entity.CrawlerTaskEntity;
import com.lingque.geo.crawler.mapper.CrawlerTaskMapper;
import com.lingque.geo.crawler.service.CrawlerService;
import com.lingque.geo.monitoring.plan.dto.MonitoringPlanDtos.MarketSettingResponse;
import com.lingque.geo.monitoring.plan.dto.MonitoringPlanDtos.MarketSettingUpdateRequest;
import com.lingque.geo.monitoring.plan.dto.MonitoringPlanDtos.MonitoringPlanCreateRequest;
import com.lingque.geo.monitoring.plan.dto.MonitoringPlanDtos.MonitoringPlanResponse;
import com.lingque.geo.monitoring.plan.dto.MonitoringPlanDtos.MonitoringPlanUpdateRequest;
import com.lingque.geo.monitoring.plan.entity.MarketSettingEntity;
import com.lingque.geo.monitoring.plan.entity.MonitoringPlanEntity;
import com.lingque.geo.monitoring.plan.mapper.MarketSettingMapper;
import com.lingque.geo.monitoring.plan.mapper.MonitoringPlanMapper;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** 监测计划：用户自定义定时监测计划（CRUD + 立即执行 + 定时调度）与市场设置 */
@Service
public class MonitoringPlanService {

    private static final Logger log = LoggerFactory.getLogger(MonitoringPlanService.class);

    private static final Set<String> FREQUENCIES = Set.of("HOURLY", "DAILY", "WEEKLY", "MONTHLY");

    private final MonitoringPlanMapper planMapper;
    private final MarketSettingMapper marketSettingMapper;
    private final CrawlerTaskMapper crawlerTaskMapper;
    private final CrawlerService crawlerService;
    private final TenantGuard tenantGuard;
    private final ObjectMapper objectMapper;

    public MonitoringPlanService(
            MonitoringPlanMapper planMapper,
            MarketSettingMapper marketSettingMapper,
            CrawlerTaskMapper crawlerTaskMapper,
            CrawlerService crawlerService,
            TenantGuard tenantGuard,
            ObjectMapper objectMapper) {
        this.planMapper = planMapper;
        this.marketSettingMapper = marketSettingMapper;
        this.crawlerTaskMapper = crawlerTaskMapper;
        this.crawlerService = crawlerService;
        this.tenantGuard = tenantGuard;
        this.objectMapper = objectMapper;
    }

    // ─── 监测计划 CRUD ────────────────────────────────────

    public List<MonitoringPlanResponse> listPlans() {
        Long tenantId = tenantGuard.requireTenantId();
        List<MonitoringPlanEntity> plans = planMapper.selectList(
                new LambdaQueryWrapper<MonitoringPlanEntity>()
                        .eq(MonitoringPlanEntity::getTenantId, tenantId)
                        .orderByDesc(MonitoringPlanEntity::getCreatedAt));
        return plans.stream().map(this::toResponse).toList();
    }

    public MonitoringPlanResponse getPlan(Long id) {
        MonitoringPlanEntity plan = loadPlanForCurrentTenant(id);
        return toResponse(plan);
    }

    public MonitoringPlanResponse createPlan(MonitoringPlanCreateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();

        OffsetDateTime now = OffsetDateTime.now();
        String frequency = normalizeFrequency(request.frequency());
        List<String> questions = cleanList(request.questions());
        if (questions.isEmpty()) {
            throw new IllegalArgumentException("检测问题不能为空");
        }

        MonitoringPlanEntity plan = new MonitoringPlanEntity();
        plan.setTenantId(tenantId);
        plan.setUserId(userId);
        plan.setName(request.name().trim());
        plan.setBrandName(request.brandName().trim());
        plan.setBrandDomain(blankToNull(request.brandDomain()));
        plan.setQuestionsJson(toJson(questions));
        plan.setProvidersJson(toJson(cleanList(request.providers())));
        plan.setFrequency(frequency);
        plan.setEnabled(request.enabled() == null || request.enabled() ? 1 : 0);
        plan.setNextRunAt(request.nextRunAt() != null
                ? request.nextRunAt()
                : computeNextRun(now, frequency));
        plan.setLastRunAt(null);
        plan.setLastTaskId(null);
        plan.setErrorMessage(null);
        plan.setDeleted(0);
        plan.setCreatedAt(now);
        plan.setUpdatedAt(now);
        planMapper.insert(plan);
        return toResponse(plan);
    }

    public MonitoringPlanResponse updatePlan(Long id, MonitoringPlanUpdateRequest request) {
        MonitoringPlanEntity plan = loadPlanForCurrentTenant(id);
        OffsetDateTime now = OffsetDateTime.now();
        String frequency = normalizeFrequency(request.frequency());

        plan.setName(request.name().trim());
        plan.setBrandName(request.brandName().trim());
        plan.setBrandDomain(blankToNull(request.brandDomain()));
        plan.setQuestionsJson(toJson(cleanList(request.questions())));
        plan.setProvidersJson(toJson(cleanList(request.providers())));
        plan.setFrequency(frequency);
        plan.setEnabled(request.enabled() == null || request.enabled() ? 1 : 0);
        // 若计划从未执行且下一次执行时间已过期，则顺延到当前频率周期
        if (plan.getNextRunAt() == null
                || plan.getNextRunAt().isBefore(now)) {
            plan.setNextRunAt(computeNextRun(now, frequency));
        }
        plan.setUpdatedAt(now);
        planMapper.updateById(plan);
        return toResponse(plan);
    }

    public void deletePlan(Long id) {
        MonitoringPlanEntity plan = loadPlanForCurrentTenant(id);
        planMapper.deleteById(plan.getId());
    }

    /** 立即执行一次监测 */
    public MonitoringPlanResponse executeNow(Long id) {
        MonitoringPlanEntity plan = loadPlanForCurrentTenant(id);
        executePlan(plan);
        return toResponse(plan);
    }

    // ─── 定时调度 ─────────────────────────────────────────

    /** 扫描并执行所有已到期且启用的监测计划（由调度器每小时调用） */
    public void runDuePlans() {
        List<MonitoringPlanEntity> duePlans = planMapper.selectList(
                new LambdaQueryWrapper<MonitoringPlanEntity>()
                        .eq(MonitoringPlanEntity::getEnabled, 1)
                        .le(MonitoringPlanEntity::getNextRunAt, OffsetDateTime.now()));
        if (duePlans.isEmpty()) {
            return;
        }
        log.info("监测计划调度：本次共 {} 个计划到期", duePlans.size());
        for (MonitoringPlanEntity plan : duePlans) {
            try {
                executePlan(plan);
            } catch (Exception e) {
                log.error("监测计划执行失败, planId={}, brand={}", plan.getId(), plan.getBrandName(), e);
                plan.setErrorMessage(truncate(e.getMessage(), 500));
                plan.setUpdatedAt(OffsetDateTime.now());
                planMapper.updateById(plan);
            }
        }
    }

    /** 执行单个计划：创建并启动可见度爬虫任务，更新执行时间 */
    public void executePlan(MonitoringPlanEntity plan) {
        List<String> questions = cleanList(fromJson(plan.getQuestionsJson()));
        if (questions.isEmpty()) {
            throw new BizException("监测计划缺少检测问题");
        }

        // 注入市场设置上下文（地区/语言/目标客户）
        List<String> enriched = enrichWithMarketContext(plan.getTenantId(), questions);

        CrawlerTaskCreateRequest request = new CrawlerTaskCreateRequest(
                plan.getName() + "（定时监测）",
                plan.getBrandName(),
                plan.getBrandDomain(),
                enriched,
                cleanList(fromJson(plan.getProvidersJson())));

        OffsetDateTime now = OffsetDateTime.now();
        // 供异步爬虫任务恢复线程上下文（租户/用户）
        UserContext.setTenantId(plan.getTenantId());
        UserContext.setUserId(plan.getUserId());
        try {
            CrawlerTaskResponse task = crawlerService.createAndRunInternal(
                    request, plan.getTenantId(), plan.getUserId());
            plan.setLastTaskId(task.id());
            plan.setLastRunAt(now);
            plan.setNextRunAt(computeNextRun(now, plan.getFrequency()));
            plan.setErrorMessage(null);
            plan.setUpdatedAt(now);
            planMapper.updateById(plan);
            log.info("监测计划已触发任务, planId={}, taskId={}, brand={}",
                    plan.getId(), task.id(), plan.getBrandName());
        } finally {
            UserContext.clear();
        }
    }

    // ─── 市场设置 ─────────────────────────────────────────

    public MarketSettingResponse getMarketSetting() {
        Long tenantId = tenantGuard.requireTenantId();
        MarketSettingEntity setting = loadMarketSetting(tenantId);
        if (setting == null) {
            return new MarketSettingResponse(List.of(), List.of(), List.of(), null, null, null);
        }
        return new MarketSettingResponse(
                fromJson(setting.getCountriesJson()),
                fromJson(setting.getLanguagesJson()),
                fromJson(setting.getPriorityCountriesJson()),
                setting.getTargetUsers(),
                setting.getIndustry(),
                setting.getGoals());
    }

    public MarketSettingResponse updateMarketSetting(MarketSettingUpdateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        OffsetDateTime now = OffsetDateTime.now();
        MarketSettingEntity setting = loadMarketSetting(tenantId);
        if (setting == null) {
            setting = new MarketSettingEntity();
            setting.setTenantId(tenantId);
            setting.setDeleted(0);
            setting.setCreatedAt(now);
        }
        setting.setCountriesJson(toJson(cleanList(request.countries())));
        setting.setLanguagesJson(toJson(cleanList(request.languages())));
        setting.setPriorityCountriesJson(toJson(cleanList(request.priorityCountries())));
        setting.setTargetUsers(blankToNull(request.targetUsers()));
        setting.setIndustry(blankToNull(request.industry()));
        setting.setGoals(blankToNull(request.goals()));
        setting.setUpdatedAt(now);
        if (setting.getId() == null) {
            marketSettingMapper.insert(setting);
        } else {
            marketSettingMapper.updateById(setting);
        }
        return new MarketSettingResponse(
                cleanList(request.countries()),
                cleanList(request.languages()),
                cleanList(request.priorityCountries()),
                setting.getTargetUsers(),
                setting.getIndustry(),
                setting.getGoals());
    }

    // ─── 辅助 ─────────────────────────────────────────────

    /** 将市场设置（地区/语言/行业/目标客户）拼装为检测问题的上下文后缀 */
    private List<String> enrichWithMarketContext(Long tenantId, List<String> questions) {
        MarketSettingEntity setting = marketSettingMapper.selectOne(
                new LambdaQueryWrapper<MarketSettingEntity>()
                        .eq(MarketSettingEntity::getTenantId, tenantId)
                        .last("LIMIT 1"));
        String context = buildMarketContext(setting);
        if (context.isBlank()) {
            return questions;
        }
        List<String> enriched = new ArrayList<>(questions.size());
        for (String question : questions) {
            enriched.add(question.endsWith("。") ? question + context : question + "。" + context);
        }
        return enriched;
    }

    private String buildMarketContext(MarketSettingEntity setting) {
        if (setting == null) {
            return "";
        }
        List<String> countries = fromJson(setting.getCountriesJson());
        List<String> languages = fromJson(setting.getLanguagesJson());
        if (countries.isEmpty() && languages.isEmpty()
                && isBlank(setting.getIndustry()) && isBlank(setting.getTargetUsers())) {
            return "";
        }
        StringBuilder sb = new StringBuilder("请围绕以下市场背景进行检索与回答：");
        if (!countries.isEmpty()) {
            sb.append("监测区域：").append(String.join("、", countries)).append("；");
        }
        if (!languages.isEmpty()) {
            sb.append("目标语言：").append(String.join("、", languages)).append("；");
        }
        if (!isBlank(setting.getIndustry())) {
            sb.append("所属行业：").append(setting.getIndustry()).append("；");
        }
        if (!isBlank(setting.getTargetUsers())) {
            sb.append("目标客户：").append(setting.getTargetUsers()).append("；");
        }
        return sb.toString();
    }

    private MonitoringPlanEntity loadPlanForCurrentTenant(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        MonitoringPlanEntity plan = planMapper.selectOne(
                new LambdaQueryWrapper<MonitoringPlanEntity>()
                        .eq(MonitoringPlanEntity::getId, id)
                        .eq(MonitoringPlanEntity::getTenantId, tenantId));
        if (plan == null) {
            throw new BizException("监测计划不存在");
        }
        return plan;
    }

    private MarketSettingEntity loadMarketSetting(Long tenantId) {
        return marketSettingMapper.selectOne(
                new LambdaQueryWrapper<MarketSettingEntity>()
                        .eq(MarketSettingEntity::getTenantId, tenantId)
                        .last("LIMIT 1"));
    }

    private MonitoringPlanResponse toResponse(MonitoringPlanEntity plan) {
        String lastRunStatus = null;
        BigDecimal lastCoverageRate = null;
        if (plan.getLastTaskId() != null) {
            CrawlerTaskEntity lastTask = crawlerTaskMapper.selectById(plan.getLastTaskId());
            if (lastTask != null) {
                lastRunStatus = lastTask.status;
                lastCoverageRate = lastTask.coverageRate;
            }
        }
        return new MonitoringPlanResponse(
                plan.getId(),
                plan.getName(),
                plan.getBrandName(),
                plan.getBrandDomain(),
                fromJson(plan.getQuestionsJson()),
                fromJson(plan.getProvidersJson()),
                plan.getFrequency(),
                plan.getEnabled() != null && plan.getEnabled() == 1,
                plan.getLastRunAt(),
                plan.getNextRunAt(),
                plan.getLastTaskId(),
                lastRunStatus,
                lastCoverageRate,
                plan.getErrorMessage(),
                plan.getCreatedAt(),
                plan.getUpdatedAt());
    }

    private String normalizeFrequency(String frequency) {
        String value = frequency == null ? "DAILY" : frequency.trim().toUpperCase(Locale.ROOT);
        return FREQUENCIES.contains(value) ? value : "DAILY";
    }

    private OffsetDateTime computeNextRun(OffsetDateTime from, String frequency) {
        return switch (frequency) {
            case "HOURLY" -> from.plusHours(1);
            case "WEEKLY" -> from.plusWeeks(1);
            case "MONTHLY" -> from.plusMonths(1);
            default -> from.plusDays(1);
        };
    }

    private List<String> cleanList(List<String> values) {
        if (values == null) {
            return List.of();
        }
        Set<String> cleaned = new LinkedHashSet<>();
        for (String value : values) {
            if (value == null) {
                continue;
            }
            String item = value.trim();
            if (!item.isBlank()) {
                cleaned.add(item);
            }
        }
        return cleaned.stream().toList();
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() > max ? value.substring(0, max) : value;
    }

    private String toJson(List<String> list) {
        try {
            return objectMapper.writeValueAsString(list != null ? list : List.of());
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> fromJson(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
