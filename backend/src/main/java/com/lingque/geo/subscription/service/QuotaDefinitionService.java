package com.lingque.geo.subscription.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.subscription.entity.PlanQuotaEntity;
import com.lingque.geo.subscription.entity.SubscriptionPlanEntity;
import com.lingque.geo.subscription.enums.QuotaResourceType;
import com.lingque.geo.subscription.mapper.PlanQuotaMapper;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 套餐额度定义服务。
 *
 * <p>统一管理 plan_quota 的读取与持久化，将硬编码的配额字段转换为可动态扩展的额度定义。</p>
 */
@Service
public class QuotaDefinitionService {

    private final PlanQuotaMapper planQuotaMapper;

    public QuotaDefinitionService(PlanQuotaMapper planQuotaMapper) {
        this.planQuotaMapper = planQuotaMapper;
    }

    /**
     * 所有受系统管理的资源类型，按定义顺序返回。
     */
    public List<QuotaResourceType> allResourceTypes() {
        return Arrays.asList(QuotaResourceType.values());
    }

    /**
     * 将客户端传入的字符串配额映射转换为类型安全的枚举映射。
     */
    public Map<QuotaResourceType, Long> normalizeQuotas(Map<String, Long> quotas) {
        if (quotas == null || quotas.isEmpty()) {
            return Map.of();
        }
        Map<QuotaResourceType, Long> result = new EnumMap<>(QuotaResourceType.class);
        for (Map.Entry<String, Long> entry : quotas.entrySet()) {
            QuotaResourceType type = QuotaResourceType.fromCode(entry.getKey());
            if (type != null) {
                result.put(type, entry.getValue() != null ? entry.getValue() : 0L);
            }
        }
        return result;
    }

    /**
     * 获取指定套餐的额度定义。优先读取 plan_quota 表；若未定义则回退到 subscription_plan 实体字段。
     */
    public Map<QuotaResourceType, Long> getPlanQuotas(SubscriptionPlanEntity plan) {
        List<PlanQuotaEntity> planQuotas = planQuotaMapper.selectList(
            new LambdaQueryWrapper<PlanQuotaEntity>()
                .eq(PlanQuotaEntity::getPlanId, plan.id)
                .eq(PlanQuotaEntity::getDeleted, 0)
        );

        Map<QuotaResourceType, Long> result = new EnumMap<>(QuotaResourceType.class);
        if (planQuotas != null && !planQuotas.isEmpty()) {
            for (PlanQuotaEntity pq : planQuotas) {
                QuotaResourceType type = QuotaResourceType.fromCode(pq.resourceType);
                if (type != null) {
                    result.put(type, pq.quotaLimit != null ? pq.quotaLimit : 0L);
                }
            }
        } else {
            // 兼容旧数据：从实体字段读取
            result.put(QuotaResourceType.AI_VISIBILITY_CHECK, defaultLong(plan.aiVisibilityCheckQuota));
            result.put(QuotaResourceType.ARTICLE_GENERATE, defaultLong(plan.articleGenerateQuota));
            result.put(QuotaResourceType.CRAWLER_TASK, defaultLong(plan.crawlerTaskQuota));
            result.put(QuotaResourceType.EEAT_ASSESSMENT, defaultLong(plan.eeatAssessmentQuota));
            result.put(QuotaResourceType.CONTENT_OPTIMIZER, defaultLong(plan.contentOptimizerQuota));
            result.put(QuotaResourceType.BRAND_KNOWLEDGE_ASSET, defaultLong(plan.brandKnowledgeAssetQuota));
            result.put(QuotaResourceType.MEDIA_STORAGE, defaultLong(plan.mediaStorageQuotaMb));
            result.put(QuotaResourceType.API_REQUEST, defaultLong(plan.apiRequestQuota));
        }

        return result;
    }

    /**
     * 保存或更新套餐的额度定义。
     */
    @Transactional
    public void savePlanQuotas(Long planId, Map<QuotaResourceType, Long> quotas) {
        if (quotas == null || quotas.isEmpty()) {
            return;
        }

        List<PlanQuotaEntity> existingList = planQuotaMapper.selectList(
            new LambdaQueryWrapper<PlanQuotaEntity>()
                .eq(PlanQuotaEntity::getPlanId, planId)
                .eq(PlanQuotaEntity::getDeleted, 0)
        );
        Map<QuotaResourceType, PlanQuotaEntity> existingMap = existingList.stream()
            .filter(pq -> QuotaResourceType.fromCode(pq.resourceType) != null)
            .collect(Collectors.toMap(
                pq -> QuotaResourceType.fromCode(pq.resourceType),
                pq -> pq,
                (a, b) -> a
            ));

        for (Map.Entry<QuotaResourceType, Long> entry : quotas.entrySet()) {
            QuotaResourceType type = entry.getKey();
            Long limit = entry.getValue() != null ? entry.getValue() : 0L;

            PlanQuotaEntity existing = existingMap.get(type);
            if (existing != null) {
                existing.quotaLimit = limit;
                existing.deleted = 0;
                planQuotaMapper.updateById(existing);
            } else {
                PlanQuotaEntity pq = new PlanQuotaEntity();
                pq.planId = planId;
                pq.resourceType = type.getCode();
                pq.quotaLimit = limit;
                pq.resetPeriod = "MONTHLY";
                pq.deleted = 0;
                planQuotaMapper.insert(pq);
            }
        }
    }

    private static Long defaultLong(Long value) {
        return value != null ? value : 0L;
    }
}
