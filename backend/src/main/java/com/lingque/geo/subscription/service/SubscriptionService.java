package com.lingque.geo.subscription.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.subscription.dto.*;
import com.lingque.geo.subscription.entity.SubscriptionPlanEntity;
import com.lingque.geo.subscription.entity.TenantSubscriptionEntity;
import com.lingque.geo.subscription.entity.UsageQuotaEntity;
import com.lingque.geo.subscription.mapper.SubscriptionPlanMapper;
import com.lingque.geo.subscription.mapper.TenantSubscriptionMapper;
import com.lingque.geo.subscription.mapper.UsageQuotaMapper;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class SubscriptionService extends ServiceImpl<SubscriptionPlanMapper, SubscriptionPlanEntity> {

    private final TenantSubscriptionMapper tenantSubscriptionMapper;
    private final UsageQuotaMapper usageQuotaMapper;
    private final TenantGuard tenantGuard;
    private final RechargeService rechargeService;

    private static final List<String> RESOURCE_TYPES = Arrays.asList(
        "AI_VISIBILITY_CHECK",
        "ARTICLE_GENERATE",
        "CRAWLER_TASK",
        "EEAT_ASSESSMENT",
        "CONTENT_OPTIMIZER",
        "BRAND_KNOWLEDGE_ASSET",
        "MEDIA_STORAGE",
        "API_REQUEST"
    );

    public SubscriptionService(TenantSubscriptionMapper tenantSubscriptionMapper,
                               UsageQuotaMapper usageQuotaMapper,
                               TenantGuard tenantGuard,
                               RechargeService rechargeService) {
        this.tenantSubscriptionMapper = tenantSubscriptionMapper;
        this.usageQuotaMapper = usageQuotaMapper;
        this.tenantGuard = tenantGuard;
        this.rechargeService = rechargeService;
    }

    public List<SubscriptionPlanResponse> getAllPlans() {
        LambdaQueryWrapper<SubscriptionPlanEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SubscriptionPlanEntity::getDeleted, 0);
        wrapper.eq(SubscriptionPlanEntity::getStatus, "ACTIVE");
        wrapper.orderByAsc(SubscriptionPlanEntity::getPriority);
        return baseMapper.selectList(wrapper).stream()
            .map(SubscriptionPlanResponse::from)
            .collect(Collectors.toList());
    }

    public SubscriptionPlanResponse getPlanById(String id) {
        Long planId = parseRequiredLong(id, "套餐ID格式不正确");
        SubscriptionPlanEntity plan = baseMapper.selectById(planId);
        if (plan == null || plan.deleted != 0) {
            throw new BizException("套餐不存在");
        }
        return SubscriptionPlanResponse.from(plan);
    }

    @Transactional
    public SubscriptionPlanResponse createPlan(SubscriptionPlanCreateRequest request) {
        SubscriptionPlanEntity plan = new SubscriptionPlanEntity();
        plan.name = request.name();
        plan.shortName = request.shortName();
        plan.description = request.description();
        plan.price = request.price();
        plan.billingCycle = StringUtils.hasText(request.billingCycle()) ? request.billingCycle() : "MONTHLY";
        plan.status = StringUtils.hasText(request.status()) ? request.status() : "ACTIVE";
        plan.aiVisibilityCheckQuota = request.aiVisibilityCheckQuota() != null ? request.aiVisibilityCheckQuota() : 0L;
        plan.articleGenerateQuota = request.articleGenerateQuota() != null ? request.articleGenerateQuota() : 0L;
        plan.crawlerTaskQuota = request.crawlerTaskQuota() != null ? request.crawlerTaskQuota() : 0L;
        plan.eeatAssessmentQuota = request.eeatAssessmentQuota() != null ? request.eeatAssessmentQuota() : 0L;
        plan.contentOptimizerQuota = request.contentOptimizerQuota() != null ? request.contentOptimizerQuota() : 0L;
        plan.brandKnowledgeAssetQuota = request.brandKnowledgeAssetQuota() != null ? request.brandKnowledgeAssetQuota() : 0L;
        plan.mediaStorageQuotaMb = request.mediaStorageQuotaMb() != null ? request.mediaStorageQuotaMb() : 0L;
        plan.maxUsers = request.maxUsers() != null ? request.maxUsers() : 5;
        plan.apiRequestQuota = request.apiRequestQuota() != null ? request.apiRequestQuota() : 0L;
        plan.priority = request.priority() != null ? request.priority() : 0;
        plan.features = request.features();
        plan.deleted = 0;
        baseMapper.insert(plan);
        return SubscriptionPlanResponse.from(plan);
    }

    @Transactional
    public SubscriptionPlanResponse updatePlan(String id, SubscriptionPlanUpdateRequest request) {
        Long planId = parseRequiredLong(id, "套餐ID格式不正确");
        SubscriptionPlanEntity plan = baseMapper.selectById(planId);
        if (plan == null || plan.deleted != 0) {
            throw new BizException("套餐不存在");
        }
        if (StringUtils.hasText(request.name())) plan.name = request.name();
        if (StringUtils.hasText(request.shortName())) plan.shortName = request.shortName();
        if (request.description() != null) plan.description = request.description();
        if (request.price() != null) plan.price = request.price();
        if (StringUtils.hasText(request.billingCycle())) plan.billingCycle = request.billingCycle();
        if (StringUtils.hasText(request.status())) plan.status = request.status();
        if (request.aiVisibilityCheckQuota() != null) plan.aiVisibilityCheckQuota = request.aiVisibilityCheckQuota();
        if (request.articleGenerateQuota() != null) plan.articleGenerateQuota = request.articleGenerateQuota();
        if (request.crawlerTaskQuota() != null) plan.crawlerTaskQuota = request.crawlerTaskQuota();
        if (request.eeatAssessmentQuota() != null) plan.eeatAssessmentQuota = request.eeatAssessmentQuota();
        if (request.contentOptimizerQuota() != null) plan.contentOptimizerQuota = request.contentOptimizerQuota();
        if (request.brandKnowledgeAssetQuota() != null) plan.brandKnowledgeAssetQuota = request.brandKnowledgeAssetQuota();
        if (request.mediaStorageQuotaMb() != null) plan.mediaStorageQuotaMb = request.mediaStorageQuotaMb();
        if (request.maxUsers() != null) plan.maxUsers = request.maxUsers();
        if (request.apiRequestQuota() != null) plan.apiRequestQuota = request.apiRequestQuota();
        if (request.priority() != null) plan.priority = request.priority();
        if (request.features() != null) plan.features = request.features();
        baseMapper.updateById(plan);
        return SubscriptionPlanResponse.from(plan);
    }

    @Transactional
    public void deletePlan(String id) {
        Long planId = parseRequiredLong(id, "套餐ID格式不正确");
        SubscriptionPlanEntity plan = baseMapper.selectById(planId);
        if (plan == null || plan.deleted != 0) {
            throw new BizException("套餐不存在");
        }
        plan.deleted = 1;
        baseMapper.updateById(plan);
    }

    public TenantSubscriptionResponse getTenantSubscription() {
        Long tenantId = tenantGuard.requireTenantId();
        TenantSubscriptionEntity subscription = tenantSubscriptionMapper.selectOne(
            new LambdaQueryWrapper<TenantSubscriptionEntity>()
                .eq(TenantSubscriptionEntity::getTenantId, tenantId)
                .eq(TenantSubscriptionEntity::getDeleted, 0)
        );
        if (subscription == null) {
            subscription = createDefaultSubscription(tenantId);
        }
        SubscriptionPlanEntity plan = baseMapper.selectById(subscription.planId);
        String planName = plan != null ? plan.name : null;
        String planShortName = plan != null ? plan.shortName : null;
        return TenantSubscriptionResponse.from(subscription).withPlan(planName, planShortName);
    }

    @Transactional
    public TenantSubscriptionResponse upgradeSubscription(Long targetPlanId) {
        Long tenantId = tenantGuard.requireTenantId();

        TenantSubscriptionEntity currentSubscription = tenantSubscriptionMapper.selectOne(
            new LambdaQueryWrapper<TenantSubscriptionEntity>()
                .eq(TenantSubscriptionEntity::getTenantId, tenantId)
                .eq(TenantSubscriptionEntity::getDeleted, 0)
        );

        SubscriptionPlanEntity targetPlan = baseMapper.selectById(targetPlanId);
        if (targetPlan == null || targetPlan.deleted != 0) {
            throw new BizException("目标套餐不存在");
        }

        if (currentSubscription != null && currentSubscription.planId.equals(targetPlanId)) {
            throw new BizException("已是当前套餐，无需升级");
        }

        // 计算当前套餐剩余价值并退回钱包，再扣除目标套餐费用
        BigDecimal refundAmount = calculateRemainingValue(currentSubscription);
        BigDecimal upgradeAmount = targetPlan.price.subtract(refundAmount);
        if (upgradeAmount.compareTo(BigDecimal.ZERO) < 0) {
            upgradeAmount = BigDecimal.ZERO;
        }

        String orderNo = generateOrderNo();

        if (refundAmount.compareTo(BigDecimal.ZERO) > 0) {
            rechargeService.refundWallet(tenantId, refundAmount, "RF" + orderNo,
                "升级套餐退回剩余价值: " + refundAmount + "元");
        }
        rechargeService.deductBalance(tenantId, targetPlan.price, orderNo,
            "升级套餐: " + targetPlan.name);

        TenantSubscriptionEntity subscription;
        if (currentSubscription != null) {
            subscription = currentSubscription;
        } else {
            subscription = new TenantSubscriptionEntity();
            subscription.tenantId = tenantId;
            subscription.status = "ACTIVE";
            subscription.autoRenew = true;
            subscription.billingPeriod = "MONTHLY";
            subscription.deleted = 0;
        }
        subscription.planId = targetPlanId;
        subscription.startDate = OffsetDateTime.now();
        subscription.endDate = OffsetDateTime.now().plusMonths(1);
        subscription.totalAmount = targetPlan.price;
        subscription.paidAmount = upgradeAmount;

        if (currentSubscription != null) {
            tenantSubscriptionMapper.updateById(subscription);
        } else {
            tenantSubscriptionMapper.insert(subscription);
        }

        initUsageQuotas(tenantId, targetPlan);
        resetUsedQuotas(tenantId);

        return TenantSubscriptionResponse.from(subscription).withPlan(targetPlan.name, targetPlan.shortName);
    }

    /**
     * 计算当前订阅剩余价值，按剩余天数占整月比例折算。
     */
    private BigDecimal calculateRemainingValue(TenantSubscriptionEntity subscription) {
        if (subscription == null || subscription.endDate == null || subscription.totalAmount == null) {
            return BigDecimal.ZERO;
        }
        OffsetDateTime now = OffsetDateTime.now();
        if (now.isAfter(subscription.endDate)) {
            return BigDecimal.ZERO;
        }
        if (now.isBefore(subscription.startDate)) {
            return subscription.totalAmount;
        }
        long remainingMillis = subscription.endDate.toInstant().toEpochMilli() - now.toInstant().toEpochMilli();
        long totalMillis = subscription.endDate.toInstant().toEpochMilli() - subscription.startDate.toInstant().toEpochMilli();
        if (totalMillis <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal ratio = BigDecimal.valueOf(remainingMillis)
            .divide(BigDecimal.valueOf(totalMillis), 4, java.math.RoundingMode.HALF_UP);
        return subscription.totalAmount.multiply(ratio).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    @Transactional
    public TenantSubscriptionResponse createTenantSubscription(Long tenantId, Long planId) {
        TenantSubscriptionEntity existing = tenantSubscriptionMapper.selectOne(
            new LambdaQueryWrapper<TenantSubscriptionEntity>()
                .eq(TenantSubscriptionEntity::getTenantId, tenantId)
                .eq(TenantSubscriptionEntity::getDeleted, 0)
        );
        if (existing != null) {
            existing.deleted = 1;
            tenantSubscriptionMapper.updateById(existing);
        }
        SubscriptionPlanEntity plan = baseMapper.selectById(planId);
        if (plan == null || plan.deleted != 0) {
            throw new BizException("套餐不存在");
        }
        TenantSubscriptionEntity subscription = new TenantSubscriptionEntity();
        subscription.tenantId = tenantId;
        subscription.planId = planId;
        subscription.status = "ACTIVE";
        subscription.startDate = OffsetDateTime.now();
        subscription.endDate = OffsetDateTime.now().plusMonths(1);
        subscription.autoRenew = true;
        subscription.billingPeriod = "MONTHLY";
        subscription.totalAmount = plan.price;
        subscription.paidAmount = BigDecimal.ZERO;
        subscription.deleted = 0;
        tenantSubscriptionMapper.insert(subscription);
        initUsageQuotas(tenantId, plan);
        return TenantSubscriptionResponse.from(subscription).withPlan(plan.name, plan.shortName);
    }

    @Transactional
    public TenantSubscriptionResponse updateTenantSubscription(Long tenantId, TenantSubscriptionCreateRequest request) {
        TenantSubscriptionEntity subscription = tenantSubscriptionMapper.selectOne(
            new LambdaQueryWrapper<TenantSubscriptionEntity>()
                .eq(TenantSubscriptionEntity::getTenantId, tenantId)
                .eq(TenantSubscriptionEntity::getDeleted, 0)
        );
        if (subscription == null) {
            throw new BizException("租户订阅不存在");
        }
        if (request.planId() != null) {
            subscription.planId = request.planId();
            SubscriptionPlanEntity plan = baseMapper.selectById(request.planId());
            if (plan != null) {
                subscription.totalAmount = plan.price;
                updateUsageQuotasFromPlan(tenantId, plan);
            }
        }
        if (StringUtils.hasText(request.status())) subscription.status = request.status();
        if (request.startDate() != null) subscription.startDate = request.startDate();
        if (request.endDate() != null) subscription.endDate = request.endDate();
        if (request.autoRenew() != null) subscription.autoRenew = request.autoRenew();
        if (StringUtils.hasText(request.billingPeriod())) subscription.billingPeriod = request.billingPeriod();
        if (request.totalAmount() != null) subscription.totalAmount = request.totalAmount();
        if (request.paidAmount() != null) subscription.paidAmount = request.paidAmount();
        if (request.invoiceInfo() != null) subscription.invoiceInfo = request.invoiceInfo();
        if (request.remark() != null) subscription.remark = request.remark();
        tenantSubscriptionMapper.updateById(subscription);
        SubscriptionPlanEntity plan = baseMapper.selectById(subscription.planId);
        String planName = plan != null ? plan.name : null;
        String planShortName = plan != null ? plan.shortName : null;
        return TenantSubscriptionResponse.from(subscription).withPlan(planName, planShortName);
    }

    public List<UsageQuotaResponse> getTenantUsageQuotas() {
        Long tenantId = tenantGuard.requireTenantId();
        ensureUsageQuotasInitialized(tenantId);
        return usageQuotaMapper.selectList(
            new LambdaQueryWrapper<UsageQuotaEntity>()
                .eq(UsageQuotaEntity::getTenantId, tenantId)
                .eq(UsageQuotaEntity::getDeleted, 0)
        ).stream()
            .map(UsageQuotaResponse::from)
            .collect(Collectors.toList());
    }

    @Transactional
    public boolean checkAndConsumeQuota(String resourceType, long amount) {
        Long tenantId = tenantGuard.requireTenantId();
        return checkAndConsumeQuota(tenantId, resourceType, amount);
    }

    @Transactional
    public boolean checkAndConsumeQuota(Long tenantId, String resourceType, long amount) {
        if (tenantId == null) {
            return true;
        }
        ensureUsageQuotasInitialized(tenantId);
        UsageQuotaEntity quota = usageQuotaMapper.selectOne(
            new LambdaQueryWrapper<UsageQuotaEntity>()
                .eq(UsageQuotaEntity::getTenantId, tenantId)
                .eq(UsageQuotaEntity::getResourceType, resourceType)
                .eq(UsageQuotaEntity::getDeleted, 0)
        );
        if (quota == null) {
            return true;
        }
        if (quota.quotaLimit != null && quota.quotaLimit > 0 && quota.used + amount > quota.quotaLimit) {
            return false;
        }
        quota.used = quota.used + amount;
        quota.updatedAt = OffsetDateTime.now();
        usageQuotaMapper.updateById(quota);
        return true;
    }

    private TenantSubscriptionEntity createDefaultSubscription(Long tenantId) {
        SubscriptionPlanEntity freePlan = baseMapper.selectOne(
            new LambdaQueryWrapper<SubscriptionPlanEntity>()
                .eq(SubscriptionPlanEntity::getShortName, "FREE")
                .eq(SubscriptionPlanEntity::getDeleted, 0)
        );
        if (freePlan == null) {
            freePlan = baseMapper.selectOne(
                new LambdaQueryWrapper<SubscriptionPlanEntity>()
                    .eq(SubscriptionPlanEntity::getDeleted, 0)
                    .orderByAsc(SubscriptionPlanEntity::getPriority)
                    .last("LIMIT 1")
            );
        }
        if (freePlan == null) {
            throw new BizException("没有可用的套餐");
        }
        TenantSubscriptionEntity subscription = new TenantSubscriptionEntity();
        subscription.tenantId = tenantId;
        subscription.planId = freePlan.id;
        subscription.status = "ACTIVE";
        subscription.startDate = OffsetDateTime.now();
        subscription.endDate = OffsetDateTime.now().plusMonths(1);
        subscription.autoRenew = true;
        subscription.billingPeriod = "MONTHLY";
        subscription.totalAmount = freePlan.price;
        subscription.paidAmount = BigDecimal.ZERO;
        subscription.deleted = 0;
        tenantSubscriptionMapper.insert(subscription);
        initUsageQuotas(tenantId, freePlan);
        return subscription;
    }

    private void ensureUsageQuotasInitialized(Long tenantId) {
        long existingCount = usageQuotaMapper.selectCount(
            new LambdaQueryWrapper<UsageQuotaEntity>()
                .eq(UsageQuotaEntity::getTenantId, tenantId)
                .eq(UsageQuotaEntity::getDeleted, 0)
        );
        if (existingCount == 0) {
            // 没有有效额度记录时才初始化，避免重复创建或恢复已删除记录
            resetUsageQuotas(tenantId);
        }
    }

    @Transactional
    public void resetUsageQuotas(Long tenantId) {
        TenantSubscriptionEntity subscription = tenantSubscriptionMapper.selectOne(
            new LambdaQueryWrapper<TenantSubscriptionEntity>()
                .eq(TenantSubscriptionEntity::getTenantId, tenantId)
                .eq(TenantSubscriptionEntity::getDeleted, 0)
        );
        if (subscription != null) {
            SubscriptionPlanEntity plan = baseMapper.selectById(subscription.planId);
            if (plan != null) {
                initUsageQuotas(tenantId, plan);
            }
        }
    }

    private void initUsageQuotas(Long tenantId, SubscriptionPlanEntity plan) {
        Map<String, Long> quotaMap = Map.of(
            "AI_VISIBILITY_CHECK", plan.aiVisibilityCheckQuota,
            "ARTICLE_GENERATE", plan.articleGenerateQuota,
            "CRAWLER_TASK", plan.crawlerTaskQuota,
            "EEAT_ASSESSMENT", plan.eeatAssessmentQuota,
            "CONTENT_OPTIMIZER", plan.contentOptimizerQuota,
            "BRAND_KNOWLEDGE_ASSET", plan.brandKnowledgeAssetQuota,
            "MEDIA_STORAGE", plan.mediaStorageQuotaMb,
            "API_REQUEST", plan.apiRequestQuota
        );
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime nextReset = now.plusMonths(1).with(TemporalAdjusters.firstDayOfMonth());
        for (String resourceType : RESOURCE_TYPES) {
            UsageQuotaEntity existing = usageQuotaMapper.selectOne(
                new LambdaQueryWrapper<UsageQuotaEntity>()
                    .eq(UsageQuotaEntity::getTenantId, tenantId)
                    .eq(UsageQuotaEntity::getResourceType, resourceType)
                    .eq(UsageQuotaEntity::getDeleted, 0)
            );
            if (existing != null) {
                existing.used = 0L;
                existing.quotaLimit = quotaMap.getOrDefault(resourceType, 0L);
                existing.resetPeriod = "MONTHLY";
                existing.lastResetAt = now;
                existing.nextResetAt = nextReset;
                existing.deleted = 0;
                usageQuotaMapper.updateById(existing);
            } else {
                UsageQuotaEntity quota = new UsageQuotaEntity();
                quota.tenantId = tenantId;
                quota.resourceType = resourceType;
                quota.used = 0L;
                quota.quotaLimit = quotaMap.getOrDefault(resourceType, 0L);
                quota.resetPeriod = "MONTHLY";
                quota.lastResetAt = now;
                quota.nextResetAt = nextReset;
                quota.deleted = 0;
                usageQuotaMapper.insert(quota);
            }
        }
    }

    private void updateUsageQuotasFromPlan(Long tenantId, SubscriptionPlanEntity plan) {
        Map<String, Long> quotaMap = Map.of(
            "AI_VISIBILITY_CHECK", plan.aiVisibilityCheckQuota,
            "ARTICLE_GENERATE", plan.articleGenerateQuota,
            "CRAWLER_TASK", plan.crawlerTaskQuota,
            "EEAT_ASSESSMENT", plan.eeatAssessmentQuota,
            "CONTENT_OPTIMIZER", plan.contentOptimizerQuota,
            "BRAND_KNOWLEDGE_ASSET", plan.brandKnowledgeAssetQuota,
            "MEDIA_STORAGE", plan.mediaStorageQuotaMb,
            "API_REQUEST", plan.apiRequestQuota
        );
        for (String resourceType : RESOURCE_TYPES) {
            UsageQuotaEntity quota = usageQuotaMapper.selectOne(
                new LambdaQueryWrapper<UsageQuotaEntity>()
                    .eq(UsageQuotaEntity::getTenantId, tenantId)
                    .eq(UsageQuotaEntity::getResourceType, resourceType)
                    .eq(UsageQuotaEntity::getDeleted, 0)
            );
            if (quota != null) {
                quota.quotaLimit = quotaMap.getOrDefault(resourceType, 0L);
                quota.updatedAt = OffsetDateTime.now();
                usageQuotaMapper.updateById(quota);
            }
        }
    }

    private void resetUsedQuotas(Long tenantId) {
        List<UsageQuotaEntity> quotas = usageQuotaMapper.selectList(
            new LambdaQueryWrapper<UsageQuotaEntity>()
                .eq(UsageQuotaEntity::getTenantId, tenantId)
                .eq(UsageQuotaEntity::getDeleted, 0)
        );
        for (UsageQuotaEntity quota : quotas) {
            quota.used = 0L;
            quota.updatedAt = OffsetDateTime.now();
            usageQuotaMapper.updateById(quota);
        }
    }

    private Long parseRequiredLong(String id, String message) {
        try {
            return Long.valueOf(id);
        } catch (Exception e) {
            throw new BizException(message);
        }
    }

    private String generateOrderNo() {
        return "SO" + System.currentTimeMillis() + String.format("%04d", (int) (Math.random() * 10000));
    }
}
