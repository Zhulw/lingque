package com.lingque.geo.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.platform.dto.PlatformTenantSubscriptionResponse;
import com.lingque.geo.subscription.dto.UsageQuotaResponse;
import com.lingque.geo.subscription.entity.TenantSubscriptionEntity;
import com.lingque.geo.subscription.entity.UsageQuotaEntity;
import com.lingque.geo.subscription.mapper.TenantSubscriptionMapper;
import com.lingque.geo.subscription.mapper.UsageQuotaMapper;
import com.lingque.geo.subscription.service.SubscriptionService;
import com.lingque.geo.tenant.entity.TenantEntity;
import com.lingque.geo.tenant.mapper.TenantMapper;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 平台侧套餐与配额管理：租户订阅列表、套餐指派、租户配额调整。
 */
@Service
public class PlatformSubscriptionService {

    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;
    private final TenantMapper tenantMapper;
    private final TenantSubscriptionMapper tenantSubscriptionMapper;
    private final UsageQuotaMapper usageQuotaMapper;
    private final SubscriptionService subscriptionService;

    public PlatformSubscriptionService(JdbcTemplate jdbcTemplate,
                                       TenantGuard tenantGuard,
                                       TenantMapper tenantMapper,
                                       TenantSubscriptionMapper tenantSubscriptionMapper,
                                       UsageQuotaMapper usageQuotaMapper,
                                       SubscriptionService subscriptionService) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
        this.tenantMapper = tenantMapper;
        this.tenantSubscriptionMapper = tenantSubscriptionMapper;
        this.usageQuotaMapper = usageQuotaMapper;
        this.subscriptionService = subscriptionService;
    }

    /** 平台超管：列出全部租户及其订阅、套餐与配额使用情况 */
    public List<PlatformTenantSubscriptionResponse> listTenantSubscriptions() {
        tenantGuard.requirePlatformAdmin();

        List<TenantEntity> tenants = tenantMapper.selectList(
                new LambdaQueryWrapper<TenantEntity>()
                        .eq(TenantEntity::getDeleted, 0)
                        .orderByAsc(TenantEntity::getCreatedAt));

        List<UsageQuotaEntity> quotas = usageQuotaMapper.selectList(
                new LambdaQueryWrapper<UsageQuotaEntity>()
                        .eq(UsageQuotaEntity::getDeleted, 0));

        Map<Long, List<UsageQuotaEntity>> quotaByTenant = quotas.stream()
                .collect(Collectors.groupingBy(UsageQuotaEntity::getTenantId));

        List<PlatformTenantSubscriptionResponse> result = new ArrayList<>();
        for (TenantEntity tenant : tenants) {
            TenantSubscriptionEntity subscription = findActiveSubscription(tenant.id);
            String planName = null;
            String planShortName = null;
            if (subscription != null && subscription.planId != null) {
                Map<String, Object> plan = jdbcTemplate.queryForMap(
                        "SELECT name, short_name FROM subscription_plan WHERE id = ? AND deleted = 0",
                        subscription.planId);
                planName = (String) plan.get("name");
                planShortName = (String) plan.get("short_name");
            }
            List<UsageQuotaResponse> quotaResponses = quotaByTenant.getOrDefault(tenant.id, List.of())
                    .stream().map(UsageQuotaResponse::from).collect(Collectors.toList());

            result.add(new PlatformTenantSubscriptionResponse(
                    tenant.id,
                    tenant.name,
                    tenant.status,
                    subscription != null ? subscription.planId : null,
                    planName,
                    planShortName,
                    subscription != null ? subscription.status : null,
                    subscription != null && subscription.startDate != null
                            ? subscription.startDate.toInstant().toString() : null,
                    subscription != null && subscription.endDate != null
                            ? subscription.endDate.toInstant().toString() : null,
                    quotaResponses));
        }
        return result;
    }

    /** 平台超管：为租户指派套餐（覆盖当前订阅，重建配额） */
    @Transactional
    public PlatformTenantSubscriptionResponse assignPlan(Long tenantId, Long planId) {
        tenantGuard.requirePlatformAdmin();
        if (tenantId == null || planId == null) {
            throw new BizException("租户与套餐不能为空");
        }
        TenantEntity tenant = tenantMapper.selectById(tenantId);
        if (tenant == null || tenant.deleted != 0) {
            throw new BizException("租户不存在");
        }
        subscriptionService.createTenantSubscription(tenantId, planId);
        return findTenantSubscription(tenant);
    }

    /** 平台超管：调整租户某类资源配额（仅调整上限，不重置已用量） */
    @Transactional
    public UsageQuotaResponse adjustQuota(Long tenantId, String resourceType, Long quotaLimit) {
        tenantGuard.requirePlatformAdmin();
        if (tenantId == null || resourceType == null || quotaLimit == null || quotaLimit < 0) {
            throw new BizException("租户、资源类型与额度上限不能为空且不能为负");
        }
        UsageQuotaEntity quota = usageQuotaMapper.selectOne(
                new LambdaQueryWrapper<UsageQuotaEntity>()
                        .eq(UsageQuotaEntity::getTenantId, tenantId)
                        .eq(UsageQuotaEntity::getResourceType, resourceType)
                        .eq(UsageQuotaEntity::getDeleted, 0));
        if (quota == null) {
            quota = new UsageQuotaEntity();
            quota.tenantId = tenantId;
            quota.resourceType = resourceType;
            quota.used = 0L;
            quota.resetPeriod = "MONTHLY";
            quota.lastResetAt = OffsetDateTime.now();
            quota.nextResetAt = OffsetDateTime.now().plusMonths(1);
            quota.deleted = 0;
        }
        quota.quotaLimit = quotaLimit;
        if (quota.id != null) {
            usageQuotaMapper.updateById(quota);
        } else {
            usageQuotaMapper.insert(quota);
        }
        return UsageQuotaResponse.from(quota);
    }

    private TenantSubscriptionEntity findActiveSubscription(Long tenantId) {
        return tenantSubscriptionMapper.selectOne(
                new LambdaQueryWrapper<TenantSubscriptionEntity>()
                        .eq(TenantSubscriptionEntity::getTenantId, tenantId)
                        .eq(TenantSubscriptionEntity::getDeleted, 0)
                        .orderByDesc(TenantSubscriptionEntity::getCreatedAt)
                        .last("LIMIT 1"));
    }

    private PlatformTenantSubscriptionResponse findTenantSubscription(TenantEntity tenant) {
        TenantSubscriptionEntity subscription = findActiveSubscription(tenant.id);
        String planName = null;
        String planShortName = null;
        if (subscription != null && subscription.planId != null) {
            Map<String, Object> plan = jdbcTemplate.queryForMap(
                    "SELECT name, short_name FROM subscription_plan WHERE id = ? AND deleted = 0",
                    subscription.planId);
            planName = (String) plan.get("name");
            planShortName = (String) plan.get("short_name");
        }
        List<UsageQuotaResponse> quotaResponses = usageQuotaMapper.selectList(
                        new LambdaQueryWrapper<UsageQuotaEntity>()
                                .eq(UsageQuotaEntity::getTenantId, tenant.id)
                                .eq(UsageQuotaEntity::getDeleted, 0))
                .stream().map(UsageQuotaResponse::from).collect(Collectors.toList());
        return new PlatformTenantSubscriptionResponse(
                tenant.id, tenant.name, tenant.status,
                subscription != null ? subscription.planId : null,
                planName, planShortName,
                subscription != null ? subscription.status : null,
                subscription != null && subscription.startDate != null
                        ? subscription.startDate.toInstant().toString() : null,
                subscription != null && subscription.endDate != null
                        ? subscription.endDate.toInstant().toString() : null,
                quotaResponses);
    }
}
