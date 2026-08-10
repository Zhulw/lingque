package com.lingque.geo.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lingque.geo.auth.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class TenantIsolationHandlerTest {

  private final TenantIsolationHandler handler = new TenantIsolationHandler();

  @AfterEach
  void clearContext() {
    UserContext.clear();
  }

  @Test
  void tenantUserIsAlwaysBoundToCurrentTenant() {
    UserContext.setRole("TENANT_MEMBER");
    UserContext.setTenantId(42L);

    assertFalse(handler.ignoreTable("article"));
    assertFalse(handler.ignoreTable("public.\"sys_user\""));
    assertEquals("42", handler.getTenantId().toString());
  }

  @Test
  void authenticatedUserWithoutTenantFailsClosed() {
    UserContext.setRole("TENANT_ADMIN");

    assertFalse(handler.ignoreTable("article"));
    assertEquals("-1", handler.getTenantId().toString());
  }

  @Test
  void platformAdminCanExplicitlyQueryAcrossTenants() {
    UserContext.setRole("PLATFORM_ADMIN");

    assertTrue(handler.ignoreTable("article"));
  }

  @Test
  void publicAndSystemExecutionRemainExplicitlyScoped() {
    assertTrue(handler.ignoreTable("article"));
    assertTrue(handler.ignoreTable("subscription_plan"));
  }

  @Test
  void coversJdbcOnlyAndNewCustomerTables() {
    assertTrue(handler.isTenantScopedTable("brand_knowledge_item"));
    assertTrue(handler.isTenantScopedTable("customer_support_ticket"));
    assertTrue(handler.isTenantScopedTable("media_outlet"));
    assertTrue(handler.isTenantScopedTable("acquisition_campaign"));
    assertTrue(handler.isTenantScopedTable("acquisition_platform_connection"));
    assertTrue(handler.isTenantScopedTable("ai_employee_profile"));
    assertTrue(handler.isTenantScopedTable("private_customer"));
    assertTrue(handler.isTenantScopedTable("private_message"));
    assertTrue(handler.isTenantScopedTable("enterprise_prospect"));
  }
}
