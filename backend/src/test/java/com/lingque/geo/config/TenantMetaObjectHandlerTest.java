package com.lingque.geo.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.lingque.geo.auth.UserContext;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class TenantMetaObjectHandlerTest {

  private final TenantMetaObjectHandler handler = new TenantMetaObjectHandler();

  @AfterEach
  void clearContext() {
    UserContext.clear();
  }

  @Test
  void overwritesForgedTenantOnInsertAndUpdate() {
    TenantOwnedRecord record = new TenantOwnedRecord();
    record.tenantId = 999L;
    UserContext.setRole("TENANT_MEMBER");
    UserContext.setTenantId(7L);

    handler.insertFill(SystemMetaObject.forObject(record));
    assertEquals(7L, record.tenantId);

    record.tenantId = 888L;
    handler.updateFill(SystemMetaObject.forObject(record));
    assertEquals(7L, record.tenantId);
  }

  @Test
  void platformAdminKeepsExplicitTenantTarget() {
    TenantOwnedRecord record = new TenantOwnedRecord();
    record.tenantId = 12L;
    UserContext.setRole("PLATFORM_ADMIN");

    handler.insertFill(SystemMetaObject.forObject(record));
    assertEquals(12L, record.tenantId);
  }

  static class TenantOwnedRecord {
    private Long tenantId;

    public Long getTenantId() {
      return tenantId;
    }

    public void setTenantId(Long tenantId) {
      this.tenantId = tenantId;
    }
  }
}
