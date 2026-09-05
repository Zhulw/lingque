package com.lingque.geo.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.system.dto.SystemSettingsResponse;
import com.lingque.geo.system.dto.SystemSettingsUpdateRequest;
import com.lingque.geo.system.entity.UserSystemSettingEntity;
import com.lingque.geo.system.mapper.UserSystemSettingMapper;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Stores advanced preferences per tenant (company-shared), scoped by tenant as defense in depth. */
@Service
public class SystemSettingsService {
  private final TenantGuard tenantGuard;
  private final UserSystemSettingMapper mapper;

  public SystemSettingsService(TenantGuard tenantGuard, UserSystemSettingMapper mapper) {
    this.tenantGuard = tenantGuard;
    this.mapper = mapper;
  }

  public SystemSettingsResponse get() {
    UserSystemSettingEntity entity = findCurrent();
    if (entity == null) return SystemSettingsResponse.defaults();
    return toResponse(entity);
  }

  @Transactional
  public SystemSettingsResponse update(SystemSettingsUpdateRequest request) {
    // 高级参数属于公司级共享设置，仅企业管理员可修改，避免成员互相覆盖
    tenantGuard.requireTenantAdmin();
    Long tenantId = effectiveTenantId();
    UserSystemSettingEntity entity = findCurrent();
    LocalDateTime now = LocalDateTime.now();
    if (entity == null) {
      entity = new UserSystemSettingEntity();
      entity.tenantId = tenantId;
      entity.userId = 0L; // 公司级共享记录：同企业所有账号共用
      entity.concurrencyLimit = 5;
      entity.visibilityThreshold = 30;
      entity.competitorSensitivity = "medium";
      entity.dataRetentionDays = 90;
      entity.createdAt = now;
      entity.deleted = 0;
    }
    if (request.concurrencyLimit() != null) entity.concurrencyLimit = request.concurrencyLimit();
    if (request.visibilityThreshold() != null) entity.visibilityThreshold = request.visibilityThreshold();
    if (request.competitorSensitivity() != null) entity.competitorSensitivity = request.competitorSensitivity();
    if (request.dataRetentionDays() != null) entity.dataRetentionDays = request.dataRetentionDays();
    entity.updatedAt = now;
    if (entity.id == null) mapper.insert(entity); else mapper.updateById(entity);
    return toResponse(entity);
  }

  private UserSystemSettingEntity findCurrent() {
    return mapper.selectOne(new LambdaQueryWrapper<UserSystemSettingEntity>()
        .eq(UserSystemSettingEntity::getTenantId, effectiveTenantId())
        .eq(UserSystemSettingEntity::getUserId, 0L)
        .eq(UserSystemSettingEntity::getDeleted, 0)
        .last("LIMIT 1"));
  }

  private SystemSettingsResponse toResponse(UserSystemSettingEntity entity) {
    return new SystemSettingsResponse(
        entity.concurrencyLimit, entity.visibilityThreshold,
        entity.competitorSensitivity, entity.dataRetentionDays);
  }

  private Long effectiveTenantId() {
    Long tenantId = tenantGuard.getTenantIdOrNull();
    return tenantId == null ? 0L : tenantId;
  }
}
