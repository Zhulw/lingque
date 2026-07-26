package com.lingque.geo.subscription.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.subscription.config.PaymentProperties;
import com.lingque.geo.subscription.dto.RechargeCreateRequest;
import com.lingque.geo.subscription.dto.RechargeOrderResponse;
import com.lingque.geo.subscription.entity.RechargeOrderEntity;
import com.lingque.geo.subscription.entity.TenantWalletEntity;
import com.lingque.geo.subscription.entity.TransactionRecordEntity;
import com.lingque.geo.subscription.mapper.RechargeOrderMapper;
import com.lingque.geo.subscription.mapper.TenantWalletMapper;
import com.lingque.geo.subscription.mapper.TransactionRecordMapper;
import com.lingque.geo.subscription.payment.PaymentChannelFactory;
import com.lingque.geo.subscription.payment.impl.MockPaymentChannel;
import java.math.BigDecimal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RechargeServiceTest {

    @Mock
    private TenantWalletMapper walletMapper;

    @Mock
    private RechargeOrderMapper orderMapper;

    @Mock
    private TransactionRecordMapper transactionMapper;

    private TenantGuard tenantGuard;

    private PaymentChannelFactory paymentChannelFactory;

    private PaymentProperties paymentProperties;

    @InjectMocks
    private RechargeService rechargeService;

    private static final Long TENANT_ID = 1L;

    @BeforeEach
    void setUp() {
        UserContext.setTenantId(TENANT_ID);
        UserContext.setUserId(10L);
        tenantGuard = new TenantGuard();
        paymentProperties = new PaymentProperties();
        paymentProperties.setSimulateEnabled(true);
        paymentChannelFactory = new PaymentChannelFactory(java.util.List.of(new MockPaymentChannel()));
        rechargeService = new RechargeService(
            walletMapper, orderMapper, transactionMapper,
            tenantGuard, paymentChannelFactory, paymentProperties
        );
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void getTenantWallet_createsWalletWhenMissing() {
        when(walletMapper.selectOne(any())).thenReturn(null);

        rechargeService.getTenantWallet();

        verify(walletMapper).insert(argThat((TenantWalletEntity wallet) ->
            wallet.tenantId.equals(TENANT_ID) &&
            BigDecimal.ZERO.compareTo(wallet.balance) == 0
        ));
    }

    @Test
    void createRechargeOrder_successWithMockChannel() {
        RechargeCreateRequest request = new RechargeCreateRequest(new BigDecimal("100"), "MOCK");

        RechargeOrderResponse response = rechargeService.createRechargeOrder(request);

        assertNotNull(response);
        assertEquals(new BigDecimal("100"), response.amount());
        assertEquals("MOCK", response.channel());
        assertEquals("PAYING", response.status());
        verify(orderMapper).insert(any(RechargeOrderEntity.class));
    }

    @Test
    void createRechargeOrder_rejectsInvalidAmount() {
        RechargeCreateRequest request = new RechargeCreateRequest(new BigDecimal("0.001"), "MOCK");

        assertThrows(BizException.class, () -> rechargeService.createRechargeOrder(request));
    }

    @Test
    void createRechargeOrder_rejectsUnsupportedChannel() {
        RechargeCreateRequest request = new RechargeCreateRequest(new BigDecimal("10"), "UNKNOWN");

        assertThrows(BizException.class, () -> rechargeService.createRechargeOrder(request));
    }

    @Test
    void simulatePayment_creditsWallet() {
        RechargeOrderEntity order = new RechargeOrderEntity();
        order.orderNo = "RC123";
        order.tenantId = TENANT_ID;
        order.amount = new BigDecimal("200");
        order.channel = "MOCK";
        order.status = "PAYING";
        order.expireTime = java.time.OffsetDateTime.now().plusMinutes(10);
        when(orderMapper.selectOne(any())).thenReturn(order);
        when(orderMapper.atomicMarkSuccess(eq("RC123"), any(), any())).thenReturn(1);

        TenantWalletEntity wallet = new TenantWalletEntity();
        wallet.tenantId = TENANT_ID;
        wallet.balance = new BigDecimal("200");
        when(walletMapper.selectOne(any())).thenReturn(wallet);
        when(transactionMapper.selectCount(any())).thenReturn(0L);

        when(walletMapper.atomicCredit(TENANT_ID, new BigDecimal("200"))).thenReturn(1);

        rechargeService.simulatePayment("RC123");

        verify(walletMapper).atomicCredit(TENANT_ID, new BigDecimal("200"));
    }

    @Test
    void simulatePayment_rejectsOrderFromAnotherTenant() {
        RechargeOrderEntity order = new RechargeOrderEntity();
        order.orderNo = "RC_OTHER";
        order.tenantId = 2L;
        order.amount = new BigDecimal("200");
        order.channel = "MOCK";
        order.status = "PAYING";
        order.expireTime = java.time.OffsetDateTime.now().plusMinutes(10);
        when(orderMapper.selectOne(any())).thenReturn(order);

        assertThrows(BizException.class, () -> rechargeService.simulatePayment("RC_OTHER"));
        verify(orderMapper, never()).atomicMarkSuccess(anyString(), any(), anyString());
    }

    @Test
    void processPaymentCallback_rejectsAnonymousMockCallback() {
        RechargeOrderEntity order = new RechargeOrderEntity();
        order.orderNo = "RC_MOCK";
        order.tenantId = TENANT_ID;
        order.amount = new BigDecimal("20");
        order.channel = "MOCK";
        order.status = "PAYING";
        order.expireTime = java.time.OffsetDateTime.now().plusMinutes(10);
        when(orderMapper.selectOne(any())).thenReturn(order);

        assertThrows(BizException.class,
            () -> rechargeService.processPaymentCallback("RC_MOCK", java.util.Map.of()));
        verify(orderMapper, never()).atomicMarkSuccess(anyString(), any(), anyString());
    }

    @Test
    void simulatePayment_failsWhenSimulateDisabled() {
        paymentProperties.setSimulateEnabled(false);

        assertThrows(BizException.class, () -> rechargeService.simulatePayment("RC123"));
    }

    @Test
    void deductBalance_failsWhenInsufficient() {
        TenantWalletEntity wallet = new TenantWalletEntity();
        wallet.balance = new BigDecimal("10");
        when(walletMapper.selectOne(any())).thenReturn(wallet);
        when(walletMapper.atomicDeduct(TENANT_ID, new BigDecimal("100"))).thenReturn(0);

        assertThrows(BizException.class,
            () -> rechargeService.deductBalance(TENANT_ID, new BigDecimal("100"), "SO1", "test"));
    }

    @Test
    void deductBalance_successWhenSufficient() {
        TenantWalletEntity wallet = new TenantWalletEntity();
        wallet.balance = new BigDecimal("150");
        when(walletMapper.selectOne(any())).thenReturn(wallet);
        when(walletMapper.atomicDeduct(TENANT_ID, new BigDecimal("100"))).thenReturn(1);

        rechargeService.deductBalance(TENANT_ID, new BigDecimal("100"), "SO1", "test");

        verify(walletMapper).atomicDeduct(TENANT_ID, new BigDecimal("100"));
        verify(transactionMapper).insert(any(TransactionRecordEntity.class));
    }
}
