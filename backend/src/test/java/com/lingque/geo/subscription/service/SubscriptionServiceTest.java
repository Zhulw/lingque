package com.lingque.geo.subscription.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.subscription.dto.SubscriptionPlanCreateRequest;
import com.lingque.geo.subscription.dto.SubscriptionPlanResponse;
import com.lingque.geo.subscription.dto.TenantSubscriptionResponse;
import com.lingque.geo.subscription.entity.SubscriptionPlanEntity;
import com.lingque.geo.subscription.entity.TenantSubscriptionEntity;
import com.lingque.geo.subscription.entity.UsageQuotaEntity;
import com.lingque.geo.subscription.enums.QuotaResourceType;
import com.lingque.geo.subscription.mapper.PlanQuotaMapper;
import com.lingque.geo.subscription.mapper.SubscriptionPlanMapper;
import com.lingque.geo.subscription.mapper.TenantSubscriptionMapper;
import com.lingque.geo.subscription.mapper.UsageQuotaMapper;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceTest {

    @Mock
    private TenantSubscriptionMapper tenantSubscriptionMapper;

    @Mock
    private UsageQuotaMapper usageQuotaMapper;

    private FakeRechargeService rechargeService;

    @Mock
    private QuotaDefinitionService quotaDefinitionService;

    @Mock
    private PlanQuotaMapper planQuotaMapper;

    @Mock
    private com.lingque.geo.subscription.mapper.QuotaWarningRecordMapper quotaWarningRecordMapper;

    @Mock
    private SubscriptionPlanMapper subscriptionPlanMapper;

    private SubscriptionService subscriptionService;

    private static final Long TENANT_ID = 1L;

    @BeforeEach
    void setUp() {
        UserContext.setTenantId(TENANT_ID);
        rechargeService = new FakeRechargeService();
        subscriptionService = new SubscriptionService(
            tenantSubscriptionMapper, usageQuotaMapper,
            new TenantGuard(), rechargeService, quotaDefinitionService, planQuotaMapper,
            quotaWarningRecordMapper
        );
        ReflectionTestUtils.setField(subscriptionService, "baseMapper", subscriptionPlanMapper);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void createPlan_withLegacyQuotaFields_savesPlanQuotas() {
        when(quotaDefinitionService.normalizeQuotas(any())).thenReturn(Collections.emptyMap());

        SubscriptionPlanCreateRequest request = new SubscriptionPlanCreateRequest(
            "Pro", "PRO", "Pro plan", new BigDecimal("99"),
            "MONTHLY", "ACTIVE",
            100L, 200L, 50L, 30L, 30L, 100L, 1024L,
            10, 10000L, 1, "features", null
        );

        SubscriptionPlanResponse response = subscriptionService.createPlan(request);

        assertNotNull(response);
        assertEquals("Pro", response.name());
        assertEquals(new BigDecimal("99"), response.price());
        verify(subscriptionPlanMapper).insert(any(SubscriptionPlanEntity.class));
        verify(quotaDefinitionService).savePlanQuotas(any(), any());
    }

    @Test
    void getAllPlans_returnsOnlyActivePlans() {
        SubscriptionPlanEntity plan = new SubscriptionPlanEntity();
        plan.id = 1L;
        plan.name = "Free";
        plan.shortName = "FREE";
        plan.status = "ACTIVE";
        plan.deleted = 0;
        plan.price = BigDecimal.ZERO;

        when(subscriptionPlanMapper.selectList(any())).thenReturn(List.of(plan));
        when(planQuotaMapper.selectList(any())).thenReturn(Collections.emptyList());

        List<SubscriptionPlanResponse> plans = subscriptionService.getAllPlans();

        assertEquals(1, plans.size());
        assertEquals("Free", plans.get(0).name());
    }

    @Test
    void upgradeSubscription_changesPlanAndInitializesQuotas() {
        TenantSubscriptionEntity current = new TenantSubscriptionEntity();
        current.tenantId = TENANT_ID;
        current.planId = 1L;
        current.status = "ACTIVE";
        current.startDate = OffsetDateTime.now().minusDays(15);
        current.endDate = OffsetDateTime.now().plusDays(15);
        current.totalAmount = new BigDecimal("50");
        current.paidAmount = new BigDecimal("50");
        current.deleted = 0;

        SubscriptionPlanEntity targetPlan = new SubscriptionPlanEntity();
        targetPlan.id = 2L;
        targetPlan.name = "Pro";
        targetPlan.shortName = "PRO";
        targetPlan.price = new BigDecimal("100");
        targetPlan.deleted = 0;
        targetPlan.aiVisibilityCheckQuota = 100L;
        targetPlan.articleGenerateQuota = 200L;

        when(tenantSubscriptionMapper.selectOne(any())).thenReturn(current);
        when(subscriptionPlanMapper.selectById(2L)).thenReturn(targetPlan);
        when(quotaDefinitionService.allResourceTypes()).thenReturn(List.of(QuotaResourceType.values()));
        when(quotaDefinitionService.getPlanQuotas(targetPlan)).thenReturn(
            Map.of(QuotaResourceType.ARTICLE_GENERATE, 200L)
        );

        TenantSubscriptionResponse response = subscriptionService.upgradeSubscription(2L);

        assertEquals(2L, response.planId());
        assertTrue(rechargeService.refundCalled);
        assertTrue(rechargeService.deductCalled);
    }

    @Test
    void getTenantUsageQuotas_initializesWhenEmpty() {
        TenantSubscriptionEntity subscription = new TenantSubscriptionEntity();
        subscription.tenantId = TENANT_ID;
        subscription.planId = 1L;
        subscription.status = "ACTIVE";
        subscription.deleted = 0;

        SubscriptionPlanEntity plan = new SubscriptionPlanEntity();
        plan.id = 1L;
        plan.aiVisibilityCheckQuota = 100L;
        plan.articleGenerateQuota = 200L;

        when(tenantSubscriptionMapper.selectOne(any())).thenReturn(subscription);
        when(subscriptionPlanMapper.selectById(1L)).thenReturn(plan);
        when(usageQuotaMapper.selectCount(any())).thenReturn(0L);
        when(quotaDefinitionService.allResourceTypes()).thenReturn(List.of(QuotaResourceType.values()));
        when(quotaDefinitionService.getPlanQuotas(plan)).thenReturn(
            Map.of(QuotaResourceType.ARTICLE_GENERATE, 200L)
        );

        subscriptionService.getTenantUsageQuotas();

        verify(usageQuotaMapper, atLeastOnce()).insert(any(UsageQuotaEntity.class));
    }

    @Test
    void checkAndConsumeQuota_succeedsWhenQuotaAvailable() {
        TenantSubscriptionEntity subscription = new TenantSubscriptionEntity();
        subscription.tenantId = TENANT_ID;
        subscription.planId = 1L;
        subscription.status = "ACTIVE";
        subscription.endDate = OffsetDateTime.now().plusDays(1);
        subscription.deleted = 0;

        when(tenantSubscriptionMapper.selectOne(any())).thenReturn(subscription);
        when(usageQuotaMapper.selectCount(any())).thenReturn(1L);
        when(usageQuotaMapper.atomicConsume(TENANT_ID, QuotaResourceType.ARTICLE_GENERATE.getCode(), 1L)).thenReturn(1);

        boolean result = subscriptionService.checkAndConsumeQuota(TENANT_ID, QuotaResourceType.ARTICLE_GENERATE.getCode(), 1L);

        assertTrue(result);
    }

    static class FakeRechargeService extends RechargeService {
        boolean refundCalled = false;
        boolean deductCalled = false;

        FakeRechargeService() {
            super(null, null, null, null, null, null);
        }

        @Override
        public void refundWallet(Long tenantId, java.math.BigDecimal amount, String orderNo, String description) {
            refundCalled = true;
        }

        @Override
        public void deductBalance(Long tenantId, java.math.BigDecimal amount, String orderNo, String description) {
            deductCalled = true;
        }
    }
}
