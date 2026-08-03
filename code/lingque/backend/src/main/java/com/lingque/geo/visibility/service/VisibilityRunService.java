package com.lingque.geo.visibility.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.visibility.VisibilityRunStatus;
import com.lingque.geo.subscription.service.SubscriptionService;
import com.lingque.geo.visibility.dto.VisibilityRunCreateRequest;
import com.lingque.geo.visibility.dto.VisibilityRunResponse;
import com.lingque.geo.visibility.entity.VisibilityCompetitor;
import com.lingque.geo.visibility.entity.VisibilityJob;
import com.lingque.geo.visibility.entity.VisibilityPrompt;
import com.lingque.geo.visibility.entity.VisibilityRun;
import com.lingque.geo.visibility.mapper.VisibilityCompetitorMapper;
import com.lingque.geo.visibility.mapper.VisibilityJobMapper;
import com.lingque.geo.visibility.mapper.VisibilityPromptMapper;
import com.lingque.geo.visibility.mapper.VisibilityRunMapper;
import com.lingque.geo.visibility.util.VisibilityJsonUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class VisibilityRunService {

    private final VisibilityRunMapper runMapper;
    private final VisibilityPromptMapper promptMapper;
    private final VisibilityJobMapper jobMapper;
    private final VisibilityCompetitorMapper competitorMapper;
    private final VisibilityJsonUtils jsonUtils;
    private final VisibilityJobRunner jobRunner;
    private final TenantGuard tenantGuard;
    private final SubscriptionService subscriptionService;

    public VisibilityRunService(
            VisibilityRunMapper runMapper,
            VisibilityPromptMapper promptMapper,
            VisibilityJobMapper jobMapper,
            VisibilityCompetitorMapper competitorMapper,
            VisibilityJsonUtils jsonUtils,
            VisibilityJobRunner jobRunner,
            TenantGuard tenantGuard,
            SubscriptionService subscriptionService
    ) {
        this.runMapper = runMapper;
        this.promptMapper = promptMapper;
        this.jobMapper = jobMapper;
        this.competitorMapper = competitorMapper;
        this.jsonUtils = jsonUtils;
        this.jobRunner = jobRunner;
        this.tenantGuard = tenantGuard;
        this.subscriptionService = subscriptionService;
    }

    @Transactional
    public VisibilityRunResponse createRun(VisibilityRunCreateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();

        List<String> providers = cleanList(request.providers());
        List<String> prompts = cleanList(request.prompts());
        List<String> competitors = cleanList(request.competitors());

        if (providers.isEmpty()) {
            throw new IllegalArgumentException("检测平台不能为空");
        }

        if (prompts.isEmpty()) {
            throw new IllegalArgumentException("检测问题不能为空");
        }

        long totalJobs = (long) providers.size() * prompts.size();
        if (!subscriptionService.checkAndConsumeQuota("AI_VISIBILITY_CHECK", totalJobs)) {
            throw new BizException("AI可见度检测额度不足");
        }

        LocalDateTime now = LocalDateTime.now();

        VisibilityRun run = new VisibilityRun();
        run.setTenantId(tenantId);
        run.setName(request.name());
        run.setBrandName(request.brandName());
        run.setBrandAliasesJson(jsonUtils.toJson(cleanList(request.brandAliases())));
        run.setBrandDomain(blankToNull(request.brandDomain()));
        run.setIndustry(blankToNull(request.industry()));
        run.setTargetCustomer(blankToNull(request.targetCustomer()));
        run.setKeywordsJson(jsonUtils.toJson(cleanList(request.keywords())));
        run.setProvidersJson(jsonUtils.toJson(providers));
        run.setCompetitorsJson(jsonUtils.toJson(competitors));
        run.setStatus(VisibilityRunStatus.PENDING);
        run.setTotalJobs(providers.size() * prompts.size());
        run.setCompletedJobs(0);
        run.setFailedJobs(0);
        run.setCreatedAt(now);
        run.setUpdatedAt(now);
        run.setDeleted(0);
        runMapper.insert(run);

        saveCompetitors(tenantId, competitors, now);

        for (String promptText : prompts) {
            VisibilityPrompt prompt = new VisibilityPrompt();
            prompt.setTenantId(tenantId);
            prompt.setTopic(null);
            prompt.setPromptText(promptText);
            prompt.setIntentType(null);
            prompt.setIsGenerated(false);
            prompt.setIsEnabled(true);
            prompt.setUsedCount(0);
            prompt.setCreatedAt(now);
            prompt.setUpdatedAt(now);
            prompt.setDeleted(0);
            promptMapper.insert(prompt);

            for (String provider : providers) {
                VisibilityJob job = new VisibilityJob();
                job.setTenantId(tenantId);
                job.setRunId(run.getId());
                job.setPromptId(prompt.getId());
                job.setProvider(provider);
                job.setModel(provider);
                job.setQuestion(promptText);
                job.setStatus("pending");
                job.setAttemptCount(0);
                job.setMaxRetries(2);
                job.setCreatedAt(now);
                job.setUpdatedAt(now);
                job.setDeleted(0);
                jobMapper.insert(job);
            }
        }

        return toResponse(run);
    }

    public VisibilityRunResponse startRun(Long id) {
        VisibilityRun run = loadRunForCurrentTenant(id);

        if (VisibilityRunStatus.RUNNING.equals(run.getStatus())) {
            return toResponse(run);
        }

        if (!VisibilityRunStatus.PENDING.equals(run.getStatus())
                && !VisibilityRunStatus.PARTIAL_FAILED.equals(run.getStatus())
                && !VisibilityRunStatus.FAILED.equals(run.getStatus())) {
            throw new IllegalArgumentException("当前任务状态不允许启动: " + run.getStatus());
        }

        LocalDateTime now = LocalDateTime.now();
        run.setStatus(VisibilityRunStatus.RUNNING);
        run.setStartedAt(now);
        run.setCompletedAt(null);
        run.setErrorMessage(null);
        run.setUpdatedAt(now);
        runMapper.updateById(run);

        jobRunner.runAsync(id);

        return toResponse(run);
    }

    public Page<VisibilityRunResponse> pageRuns(int pageNo, int pageSize, String status,
                                                String brandName, String provider,
                                                String startTime, String endTime) {
        Long tenantId = tenantGuard.requireTenantId();

        LambdaQueryWrapper<VisibilityRun> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VisibilityRun::getTenantId, tenantId);
        wrapper.eq(VisibilityRun::getDeleted, 0);

        if (status != null && !status.isBlank()) {
            wrapper.eq(VisibilityRun::getStatus, status.trim().toLowerCase(java.util.Locale.ROOT));
        }

        if (brandName != null && !brandName.isBlank()) {
            wrapper.like(VisibilityRun::getBrandName, brandName.trim());
        }

        if (provider != null && !provider.isBlank()) {
            wrapper.like(VisibilityRun::getProvidersJson, "\"" + provider.trim() + "\"");
        }

        if (startTime != null && !startTime.isBlank()) {
            wrapper.ge(VisibilityRun::getCreatedAt, LocalDateTime.parse(startTime.trim()));
        }

        if (endTime != null && !endTime.isBlank()) {
            wrapper.le(VisibilityRun::getCreatedAt, LocalDateTime.parse(endTime.trim()));
        }

        wrapper.orderByDesc(VisibilityRun::getCreatedAt);

        Page<VisibilityRun> page = runMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);

        Page<VisibilityRunResponse> result = new Page<>();
        result.setCurrent(page.getCurrent());
        result.setSize(page.getSize());
        result.setTotal(page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toResponse).toList());

        return result;
    }

    public VisibilityRunResponse getRun(Long id) {
        VisibilityRun run = loadRunForCurrentTenant(id);
        return toResponse(run);
    }

    private VisibilityRun loadRunForCurrentTenant(Long id) {
        Long tenantId = tenantGuard.requireTenantId();

        VisibilityRun run = runMapper.selectOne(new LambdaQueryWrapper<VisibilityRun>()
                .eq(VisibilityRun::getId, id)
                .eq(VisibilityRun::getTenantId, tenantId)
                .eq(VisibilityRun::getDeleted, 0));

        if (run == null) {
            throw new IllegalArgumentException("检测任务不存在");
        }

        return run;
    }

    private void saveCompetitors(Long tenantId, List<String> competitors, LocalDateTime now) {
        for (String name : competitors) {
            Long count = competitorMapper.selectCount(new LambdaQueryWrapper<VisibilityCompetitor>()
                    .eq(VisibilityCompetitor::getTenantId, tenantId)
                    .eq(VisibilityCompetitor::getName, name));

            if (count != null && count > 0) {
                continue;
            }

            VisibilityCompetitor competitor = new VisibilityCompetitor();
            competitor.setTenantId(tenantId);
            competitor.setName(name);
            competitor.setAliasesJson("[]");
            competitor.setIsActive(true);
            competitor.setCreatedAt(now);
            competitor.setUpdatedAt(now);
            competitor.setDeleted(0);
            competitorMapper.insert(competitor);
        }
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

    private VisibilityRunResponse toResponse(VisibilityRun run) {
        return new VisibilityRunResponse(
                run.getId(),
                run.getTenantId(),
                run.getName(),
                run.getBrandName(),
                run.getIndustry(),
                run.getStatus(),
                run.getTotalJobs(),
                run.getCompletedJobs(),
                run.getFailedJobs(),
                run.getBrandMentionRate(),
                run.getRecommendRate(),
                run.getVisibilityScore(),
                run.getCreatedAt(),
                run.getStartedAt(),
                run.getCompletedAt(),
                jsonUtils.toStringList(run.getProvidersJson())
        );
    }

    @Transactional
    public void deleteRun(Long id) {
        VisibilityRun run = loadRunForCurrentTenant(id);

        runMapper.deleteById(id);

        LambdaQueryWrapper<VisibilityJob> jobWrapper = new LambdaQueryWrapper<>();
        jobWrapper.eq(VisibilityJob::getTenantId, run.getTenantId());
        jobWrapper.eq(VisibilityJob::getRunId, id);
        jobMapper.delete(jobWrapper);
    }
}
