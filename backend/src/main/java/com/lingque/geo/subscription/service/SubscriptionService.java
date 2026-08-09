package com.lingque.geo.subscription.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.subscription.dto.*;
import com.lingque.geo.subscription.entity.*;
import com.lingque.geo.subscription.enums.QuotaResourceType;
import com.lingque.geo.subscription.mapper.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.temporal.TemporalAdjusters;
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
    private final QuotaDefinitionService quotaDefinitionService;
    private final PlanQuotaMapper planQuotaMapper;
    private final QuotaWarningRecordMapper quotaWarningRecordMapper;

    public SubscriptionService(TenantSubscriptionMapper tenantSubscriptionMapper,
                               UsageQuotaMapper usageQuotaMapper,
                               TenantGuard tenantGuard,
                               RechargeService rechargeService,
                               QuotaDefinitionService quotaDefinitionService,
                               PlanQuotaMapper planQuotaMapper,
                               QuotaWarningRecordMapper quotaWarningRecordMapper) {
        this.tenantSubscriptionMapper = tenantSubscriptionMapper;
        this.usageQuotaMapper = usageQuotaMapper;
        this.tenantGuard = tenantGuard;
        this.rechargeService = rechargeService;
        this.quotaDefinitionService = quotaDefinitionService;
        this.planQuotaMapper = planQuotaMapper;
        this.quotaWarningRecordMapper = quotaWarningRecordMapper;
    }

    public List<SubscriptionPlanResponse> getAllPlans() {
        LambdaQueryWrapper<SubscriptionPlanEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SubscriptionPlanEntity::getDeleted, 0);
        wrapper.eq(SubscriptionPlanEntity::getStatus, "ACTIVE");
        wrapper.orderByAsc(SubscriptionPlanEntity::getPriority);
        List<SubscriptionPlanEntity> plans = baseMapper.selectList(wrapper);
        return plans.stream()
            .map(plan -> SubscriptionPlanResponse.from(plan, fetchPlanQuotas(plan.id)))
            .collect(Collectors.toList());
    }

    public SubscriptionPlanResponse getPlanById(String id) {
        Long planId = parseRequiredLong(id, "套餐ID格式不正确");
        SubscriptionPlanEntity plan = baseMapper.selectById(planId);
        if (plan == null || plan.deleted != 0) {
            throw new BizException("套餐不存在");
        }
        return SubscriptionPlanResponse.from(plan, fetchPlanQuotas(plan.id));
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

        Map<QuotaResourceType, Long> quotas = resolveQuotas(request.quotas(), plan);
        quotaDefinitionService.savePlanQuotas(plan.id, quotas);

        return SubscriptionPlanResponse.from(plan, fetchPlanQuotas(plan.id));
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

        Map<QuotaResourceType, Long> quotas = resolveQuotas(request.quotas(), plan);
        quotaDefinitionService.savePlanQuotas(plan.id, quotas);

        return SubscriptionPlanResponse.from(plan, fetchPlanQuotas(plan.id));
    }

    @Transactional
    public void deletePlan(String id) {
        Long planId = parseRequiredLong(id, "套餐ID格式不正确");
        SubscriptionPlanEntity plan = baseMapper.selectById(planId);
        if (plan == null || plan.deleted != 0) {
            throw new BizException("套餐不存在");
        }
        removeById(plan.id);
    }

    public TenantSubscriptionResponse getTenantSubscription() {
        Long tenantId = tenantGuard.requireTenantId();
        TenantSubscriptionEntity subscription = getActiveSubscription(tenantId);
        refreshSubscriptionStatus(subscription);
        SubscriptionPlanEntity plan = baseMapper.selectById(subscription.planId);
        String planName = plan != null ? plan.name : null;
        String planShortName = plan != null ? plan.shortName : null;
        return TenantSubscriptionResponse.from(subscription).withPlan(planName, planShortName);
    }

    @Transactional
    public TenantSubscriptionResponse upgradeSubscription(Long targetPlanId) {
        Long tenantId = tenantGuard.requireTenantId();

        TenantSubscriptionEntity currentSubscription = getActiveSubscription(tenantId);
        refreshSubscriptionStatus(currentSubscription);

        SubscriptionPlanEntity targetPlan = baseMapper.selectById(targetPlanId);
        if (targetPlan == null || targetPlan.deleted != 0) {
            throw new BizException("目标套餐不存在");
        }

        if (currentSubscription != null && currentSubscription.planId.equals(targetPlanId)) {
            throw new BizException("已是当前套餐，无需升级");
        }

        // 计算当前套餐剩余价值并退回钱包
        BigDecimal refundAmount = calculateRemainingValue(currentSubscription);
        BigDecimal upgradeAmount = targetPlan.price.subtract(refundAmount);
        if (upgradeAmount.compareTo(BigDecimal.ZERO) < 0) {
            upgradeAmount = BigDecimal.ZERO;
        }

        String orderNo = generateOrderNo();

        // 先退款入账
        if (refundAmount.compareTo(BigDecimal.ZERO) > 0) {
            rechargeService.refundWallet(tenantId, refundAmount, "RF" + orderNo,
                "升级套餐退回剩余价值: " + refundAmount + "元");
        }

        // 再校验并扣除升级费用，确保余额充足，避免透支
        if (upgradeAmount.compareTo(BigDecimal.ZERO) > 0) {
            rechargeService.deductBalance(tenantId, upgradeAmount, orderNo,
                "升级套餐: " + targetPlan.name);
        }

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
        SubscriptionPlanEntity plan = baseMapper.selectById(planId);
        if (plan == null || plan.deleted != 0) {
            throw new BizException("套餐不存在");
        }
        TenantSubscriptionEntity subscription = tenantSubscriptionMapper.selectOne(
            new LambdaQueryWrapper<TenantSubscriptionEntity>()
                .eq(TenantSubscriptionEntity::getTenantId, tenantId)
                .eq(TenantSubscriptionEntity::getDeleted, 0)
        );
        if (subscription == null) {
            // 无活动订阅：先逻辑删除该租户可能残留的旧订阅行（uk_tenant_subscription_active 仅约束 deleted=0），再新建。
            tenantSubscriptionMapper.delete(new LambdaQueryWrapper<TenantSubscriptionEntity>()
                .eq(TenantSubscriptionEntity::getTenantId, tenantId));
            subscription = new TenantSubscriptionEntity();
            subscription.tenantId = tenantId;
            subscription.status = "ACTIVE";
            subscription.autoRenew = true;
            subscription.billingPeriod = "MONTHLY";
            subscription.deleted = 0;
            tenantSubscriptionMapper.insert(subscription);
        }
        subscription.planId = planId;
        subscription.startDate = OffsetDateTime.now();
        subscription.endDate = OffsetDateTime.now().plusMonths(1);
        subscription.totalAmount = plan.price;
        subscription.paidAmount = BigDecimal.ZERO;
        tenantSubscriptionMapper.updateById(subscription);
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
                initUsageQuotas(tenantId, plan);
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
        List<UsageQuotaEntity> quotas = usageQuotaMapper.selectList(
            new LambdaQueryWrapper<UsageQuotaEntity>()
                .eq(UsageQuotaEntity::getTenantId, tenantId)
                .eq(UsageQuotaEntity::getDeleted, 0)
        );

        // 该租户各资源类型已触发的最高预警等级
        java.util.Map<String, Integer> warningMap = quotaWarningRecordMapper.selectList(
            new LambdaQueryWrapper<com.lingque.geo.subscription.entity.QuotaWarningRecordEntity>()
                .eq(com.lingque.geo.subscription.entity.QuotaWarningRecordEntity::getTenantId, tenantId)
                .eq(com.lingque.geo.subscription.entity.QuotaWarningRecordEntity::getDeleted, 0)
        ).stream()
            .collect(Collectors.toMap(
                com.lingque.geo.subscription.entity.QuotaWarningRecordEntity::getResourceType,
                com.lingque.geo.subscription.entity.QuotaWarningRecordEntity::getWarningLevel,
                Math::max,
                java.util.LinkedHashMap::new
            ));

        OffsetDateTime now = OffsetDateTime.now();
        return quotas.stream()
            .map(quota -> UsageQuotaResponse.from(quota,
                    estimateExhaustDays(quota, now),
                    warningMap.get(quota.getResourceType())))
            .collect(Collectors.toList());
    }

    /**
     * 按"已用额度 / 距上次重置的天数"估算每日消耗速率，推算剩余额度还能用几天。
     * 无使用量、无重置时间或未设上限时返回 null。
     */
    private Long estimateExhaustDays(UsageQuotaEntity quota, OffsetDateTime now) {
        if (quota.getQuotaLimit() == null || quota.getQuotaLimit() <= 0) {
            return null;
        }
        long used = quota.getUsed() == null ? 0L : quota.getUsed();
        if (used <= 0) {
            return null;
        }
        OffsetDateTime base = quota.getLastResetAt() != null ? quota.getLastResetAt() : quota.getCreatedAt();
        if (base == null) {
            return null;
        }
        long daysElapsed = Math.max(1L, java.time.Duration.between(base, now).toDays());
        double ratePerDay = (double) used / daysElapsed;
        if (ratePerDay <= 0) {
            return null;
        }
        double daysLeft = (quota.getQuotaLimit() - used) / ratePerDay;
        return Math.max(0L, (long) Math.floor(daysLeft));
    }

    @Transactional
    public boolean checkAndConsumeQuota(String resourceType, long amount) {
        Long tenantId = tenantGuard.requireTenantId();
        return checkAndConsumeQuota(tenantId, resourceType, amount);
    }

    @Transactional
    public boolean checkAndConsumeQuota(Long tenantId, String resourceType, long amount) {
        if (tenantId == null) {
            return false;
        }
        QuotaResourceType type = QuotaResourceType.fromCode(resourceType);
        if (type == null) {
            return true;
        }
        ensureUsageQuotasInitialized(tenantId);

        // 非存储类资源受订阅有效期约束
        if (type.isSubscriptionBounded()) {
            TenantSubscriptionEntity subscription = getActiveSubscription(tenantId);
            if (subscription != null && isExpired(subscription)) {
                return false;
            }
        }

        int affected = usageQuotaMapper.atomicConsume(tenantId, type.getCode(), amount);
        return affected > 0;
    }

    @Transactional
    public void refundQuota(Long tenantId, String resourceType, long amount) {
        if (tenantId == null || amount <= 0) {
            return;
        }
        QuotaResourceType type = QuotaResourceType.fromCode(resourceType);
        if (type == null) {
            return;
        }
        usageQuotaMapper.atomicRefund(tenantId, type.getCode(), amount);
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
            resetUsageQuotas(tenantId);
        }
    }

    @Transactional
    public void resetUsageQuotas(Long tenantId) {
        TenantSubscriptionEntity subscription = getActiveSubscription(tenantId);
        if (subscription != null) {
            SubscriptionPlanEntity plan = baseMapper.selectById(subscription.planId);
            if (plan != null) {
                initUsageQuotas(tenantId, plan);
            }
        }
    }

    private void initUsageQuotas(Long tenantId, SubscriptionPlanEntity plan) {
        // 新套餐生效即视为新计费周期，清理旧周期的预警记录
        quotaWarningRecordMapper.clearWarnings(tenantId);
        Map<QuotaResourceType, Long> quotaMap = quotaDefinitionService.getPlanQuotas(plan);
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime nextReset = calculateNextResetAt(now);

        for (QuotaResourceType resourceType : quotaDefinitionService.allResourceTypes()) {
            Long limit = quotaMap.getOrDefault(resourceType, 0L);
            UsageQuotaEntity existing = usageQuotaMapper.selectOne(
                new LambdaQueryWrapper<UsageQuotaEntity>()
                    .eq(UsageQuotaEntity::getTenantId, tenantId)
                    .eq(UsageQuotaEntity::getResourceType, resourceType.getCode())
                    .eq(UsageQuotaEntity::getDeleted, 0)
            );
            if (existing != null) {
                existing.used = 0L;
                existing.quotaLimit = limit;
                existing.resetPeriod = "MONTHLY";
                existing.lastResetAt = now;
                existing.nextResetAt = nextReset;
                existing.deleted = 0;
                usageQuotaMapper.updateById(existing);
            } else {
                UsageQuotaEntity quota = new UsageQuotaEntity();
                quota.tenantId = tenantId;
                quota.resourceType = resourceType.getCode();
                quota.used = 0L;
                quota.quotaLimit = limit;
                quota.resetPeriod = "MONTHLY";
                quota.lastResetAt = now;
                quota.nextResetAt = nextReset;
                quota.deleted = 0;
                usageQuotaMapper.insert(quota);
            }
        }
    }

    private List<PlanQuotaEntity> fetchPlanQuotas(Long planId) {
        return planQuotaMapper.selectList(
            new LambdaQueryWrapper<PlanQuotaEntity>()
                .eq(PlanQuotaEntity::getPlanId, planId)
                .eq(PlanQuotaEntity::getDeleted, 0)
        );
    }

    private Map<QuotaResourceType, Long> resolveQuotas(Map<String, Long> requestQuotas, SubscriptionPlanEntity plan) {
        Map<QuotaResourceType, Long> quotas = new java.util.HashMap<>(quotaDefinitionService.normalizeQuotas(requestQuotas));
        if (quotas.isEmpty()) {
            // 兼容旧字段：未传入 quotas 时，使用请求中的独立字段
            quotas.put(QuotaResourceType.AI_VISIBILITY_CHECK, plan.aiVisibilityCheckQuota);
            quotas.put(QuotaResourceType.ARTICLE_GENERATE, plan.articleGenerateQuota);
            quotas.put(QuotaResourceType.CRAWLER_TASK, plan.crawlerTaskQuota);
            quotas.put(QuotaResourceType.EEAT_ASSESSMENT, plan.eeatAssessmentQuota);
            quotas.put(QuotaResourceType.CONTENT_OPTIMIZER, plan.contentOptimizerQuota);
            quotas.put(QuotaResourceType.BRAND_KNOWLEDGE_ASSET, plan.brandKnowledgeAssetQuota);
            quotas.put(QuotaResourceType.MEDIA_STORAGE, plan.mediaStorageQuotaMb);
            quotas.put(QuotaResourceType.API_REQUEST, plan.apiRequestQuota);
        }
        return quotas;
    }

    private TenantSubscriptionEntity getActiveSubscription(Long tenantId) {
        TenantSubscriptionEntity subscription = tenantSubscriptionMapper.selectOne(
            new LambdaQueryWrapper<TenantSubscriptionEntity>()
                .eq(TenantSubscriptionEntity::getTenantId, tenantId)
                .eq(TenantSubscriptionEntity::getDeleted, 0)
        );
        if (subscription == null) {
            subscription = createDefaultSubscription(tenantId);
        }
        return subscription;
    }

    /**
     * 刷新订阅状态：如果已过期且尚未标记，则更新为 EXPIRED。
     */
    private void refreshSubscriptionStatus(TenantSubscriptionEntity subscription) {
        if (subscription == null) {
            return;
        }
        if ("ACTIVE".equals(subscription.status) && isExpired(subscription)) {
            subscription.status = "EXPIRED";
            tenantSubscriptionMapper.updateById(subscription);
        }
    }

    private boolean isExpired(TenantSubscriptionEntity subscription) {
        return subscription.endDate != null && OffsetDateTime.now().isAfter(subscription.endDate);
    }

    private OffsetDateTime calculateNextResetAt(OffsetDateTime from) {
        return from.plusMonths(1).with(TemporalAdjusters.firstDayOfMonth()).withHour(0).withMinute(0).withSecond(0).withNano(0);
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
