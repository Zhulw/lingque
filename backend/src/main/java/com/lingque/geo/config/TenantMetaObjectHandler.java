package com.lingque.geo.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.lingque.geo.auth.UserContext;
import java.util.Locale;
import org.apache.ibatis.reflection.MetaObject;

/** Prevents tenant users from inserting or moving records into another tenant. */
public class TenantMetaObjectHandler implements MetaObjectHandler {

  @Override
  public void insertFill(MetaObject metaObject) {
    enforceCurrentTenant(metaObject);
  }

  @Override
  public void updateFill(MetaObject metaObject) {
    enforceCurrentTenant(metaObject);
  }

  private void enforceCurrentTenant(MetaObject metaObject) {
    Long tenantId = UserContext.getTenantId();
    if (tenantId == null || isPlatformAdmin() || !metaObject.hasSetter("tenantId")) {
      return;
    }
    metaObject.setValue("tenantId", tenantId);
  }

  private boolean isPlatformAdmin() {
    String role = UserContext.getRole();
    return role != null
        && "PLATFORM_ADMIN".equals(role.trim().replace('-', '_').toUpperCase(Locale.ROOT));
  }
}
