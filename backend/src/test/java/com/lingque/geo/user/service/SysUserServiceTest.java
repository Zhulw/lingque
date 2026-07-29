package com.lingque.geo.user.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.subscription.mapper.TenantWalletMapper;
import com.lingque.geo.tenant.entity.TenantEntity;
import com.lingque.geo.tenant.mapper.TenantMapper;
import com.lingque.geo.user.dto.UserCreateRequest;
import com.lingque.geo.user.dto.UserResponse;
import com.lingque.geo.user.entity.SysUserEntity;
import com.lingque.geo.user.mapper.SysUserMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class SysUserServiceTest {

  private PasswordEncoder passwordEncoder;
  private TenantGuard tenantGuard;
  private TenantMapper tenantMapper;
  private TenantWalletMapper tenantWalletMapper;
  private SysUserMapper sysUserMapper;
  private SysUserService sysUserService;

  @BeforeEach
  void setUp() {
    passwordEncoder = mock(PasswordEncoder.class);
    when(passwordEncoder.encode(any())).thenAnswer(inv -> "encoded_" + inv.getArgument(0));

    tenantGuard = new TenantGuard();
    tenantMapper = mock(TenantMapper.class);
    tenantWalletMapper = mock(TenantWalletMapper.class);
    sysUserMapper = mock(SysUserMapper.class);

    sysUserService = spy(new SysUserService(passwordEncoder, tenantGuard, tenantMapper, tenantWalletMapper));
    doReturn(sysUserMapper).when(sysUserService).getBaseMapper();
    doReturn(false).when(sysUserService).save(any());
  }

  @AfterEach
  void tearDown() {
    UserContext.clear();
  }

  @Test
  void platformAdminCanCreatePlatformAdminWithoutTenantId() {
    UserContext.setRole("PLATFORM_ADMIN");
    UserContext.setUserId(1001L);

    doReturn(0L).when(sysUserService).count(any());

    UserCreateRequest request = new UserCreateRequest(
        null,
        "superadmin2",
        "admin2@lingque.com",
        "13800000000",
        "admin123456",
        "超级审核员",
        "PLATFORM_ADMIN"
    );

    UserResponse response = sysUserService.create(request);
    assertNotNull(response);
    assertEquals("superadmin2", response.username());
    assertEquals("PLATFORM_ADMIN", response.role());
    assertNull(response.tenantId());
  }

  @Test
  void platformAdminCanCreateMemberInheritingActiveTenantContext() {
    UserContext.setRole("PLATFORM_ADMIN");
    UserContext.setTenantId(2001L);

    doReturn(0L).when(sysUserService).count(any());
    when(tenantMapper.selectById(2001L)).thenReturn(new TenantEntity());

    UserCreateRequest request = new UserCreateRequest(
        null, // No tenantId in request
        "tenant_member1",
        "member1@lingque.com",
        "13900000000",
        "member123456",
        "普通成员1",
        "TENANT_MEMBER"
    );

    UserResponse response = sysUserService.create(request);
    assertNotNull(response);
    assertEquals("tenant_member1", response.username());
    assertEquals("TENANT_MEMBER", response.role());
    assertEquals(2001L, response.tenantId());
  }

  @Test
  void rejectsDuplicateEmailOnMemberCreate() {
    UserContext.setRole("TENANT_ADMIN");
    UserContext.setTenantId(2001L);

    // Mock count > 0 for email check
    doAnswer(inv -> {
      return 1L; // Email exists
    }).when(sysUserService).count(any());

    UserCreateRequest request = new UserCreateRequest(
        2001L,
        "newuser",
        "existing@lingque.com",
        "13900000000",
        "member123456",
        "重复邮箱用户",
        "TENANT_MEMBER"
    );

    assertThrows(BizException.class, () -> sysUserService.create(request));
  }

  @Test
  void deleteUserSuccess() {
    UserContext.setRole("PLATFORM_ADMIN");
    UserContext.setUserId(1001L);

    SysUserEntity target = new SysUserEntity();
    target.id = 1002L;
    target.username = "targetuser";

    doReturn(target).when(sysUserService).getOne(any());
    doReturn(true).when(sysUserService).removeById(1002L);

    assertDoesNotThrow(() -> sysUserService.delete("1002"));
    verify(sysUserService, times(1)).removeById(1002L);
  }
}
