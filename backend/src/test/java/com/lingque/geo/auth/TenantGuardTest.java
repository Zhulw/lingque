package com.lingque.geo.auth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
}
