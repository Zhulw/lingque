package com.lingque.geo.auth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lingque.geo.common.exception.BizException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class TenantGuardTest {

  private final TenantGuard tenantGuard = new TenantGuard();

  @AfterEach
  void tearDown() {
    UserContext.clear();
  }

  @Test
  void recognizesCanonicalPlatformAdminRole() {
    UserContext.setRole("PLATFORM_ADMIN");
    assertTrue(tenantGuard.isPlatformAdmin());
  }

  @Test
  void recognizesLegacyPlatformAdminRole() {
    UserContext.setRole("platform-admin");
    assertTrue(tenantGuard.isPlatformAdmin());
  }

  @Test
  void rejectsTenantAdminAsPlatformAdmin() {
    UserContext.setRole("TENANT_ADMIN");
    assertFalse(tenantGuard.isPlatformAdmin());
  }

  @Test
  void rejectsWorkspaceAccessWithoutTenantContext() {
    assertThrows(BizException.class, tenantGuard::requireTenantId);
  }
}
