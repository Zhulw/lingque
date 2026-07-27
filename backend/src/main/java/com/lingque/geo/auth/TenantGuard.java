package com.lingque.geo.auth;

import com.lingque.geo.common.exception.BizException;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class TenantGuard {

  public Long requireTenantId() {
    Long tenantId = UserContext.getTenantId();
    if (tenantId == null) {
      throw new BizException("当前账号缺少租户信息，无法访问客户工作台资源");
    }
    return tenantId;
  }

  public Long requireUserId() {
    Long userId = UserContext.getUserId();
    if (userId == null) {
      throw new BizException("当前账号缺少用户信息，请重新登录");
    }
    return userId;
  }

  public void assertSameTenant(Long ownerTenantId) {
    Long currentTenantId = requireTenantId();
    if (ownerTenantId == null || !currentTenantId.equals(ownerTenantId)) {
      throw new BizException("无权访问该资源");
    }
  }

  public boolean isPlatformAdmin() {
    return "PLATFORM_ADMIN".equals(normalizeRole(UserContext.getRole()));
  }

  public boolean isTenantAdmin() {
    return "TENANT_ADMIN".equals(normalizeRole(UserContext.getRole()));
  }

  public void requirePlatformAdmin() {
    if (!isPlatformAdmin()) {
      throw new BizException("该操作仅限平台管理员");
    }
  }

  public void requireTenantAdmin() {
    if (!isTenantAdmin()) {
      throw new BizException("该操作仅限企业管理员");
    }
  }

  public Long getTenantIdOrNull() {
    return UserContext.getTenantId();
  }

  private String normalizeRole(String role) {
    if (role == null || role.isBlank()) {
      return "";
    }
    return role.trim().replace('-', '_').toUpperCase(Locale.ROOT);
  }
}
