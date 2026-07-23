package com.lingque.geo.auth;

import com.lingque.geo.common.exception.BizException;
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
    return "platform-admin".equalsIgnoreCase(UserContext.getRole());
  }

  public Long getTenantIdOrNull() {
    return UserContext.getTenantId();
  }
}
