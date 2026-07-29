package com.lingque.geo.system.service;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.system.dto.SystemSettingsResponse;
import com.lingque.geo.system.dto.SystemSettingsUpdateRequest;
import com.lingque.geo.tenant.entity.TenantEntity;
import com.lingque.geo.tenant.mapper.TenantMapper;
import java.time.OffsetDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 系统高级设置服务：将高级设置持久化到 TenantEntity.remark JSON 字段，
 * 与 FlywheelService 的 autopilot 标记共享同一字段。
 */
@Service
public class SystemSettingsService {
  private static final Logger log = LoggerFactory.getLogger(SystemSettingsService.class);

  private final TenantGuard tenantGuard;
  private final TenantMapper tenantMapper;

  public SystemSettingsService(TenantGuard tenantGuard, TenantMapper tenantMapper) {
    this.tenantGuard = tenantGuard;
    this.tenantMapper = tenantMapper;
  }

  public SystemSettingsResponse get() {
    Long tenantId = tenantGuard.requireTenantId();
    TenantEntity tenant = tenantMapper.selectById(tenantId);
    if (tenant == null || tenant.remark == null || tenant.remark.isBlank()) {
      return SystemSettingsResponse.defaults();
    }

    String remark = tenant.remark;
    return new SystemSettingsResponse(
        parseIntParam(remark, "concurrencyLimit", 5),
        parseIntParam(remark, "visibilityThreshold", 30),
        parseStringParam(remark, "competitorSensitivity", "medium"),
        parseIntParam(remark, "dataRetentionDays", 90)
    );
  }

  @Transactional
  public SystemSettingsResponse update(SystemSettingsUpdateRequest request) {
    Long tenantId = tenantGuard.requireTenantId();
    TenantEntity tenant = tenantMapper.selectById(tenantId);
    if (tenant == null) {
      return SystemSettingsResponse.defaults();
    }

    String remark = tenant.remark != null ? tenant.remark : "";

    remark = setParam(remark, "concurrencyLimit", request.concurrencyLimit());
    remark = setParam(remark, "visibilityThreshold", request.visibilityThreshold());
    remark = setParam(remark, "competitorSensitivity", request.competitorSensitivity());
    remark = setParam(remark, "dataRetentionDays", request.dataRetentionDays());

    tenant.remark = remark;
    tenant.updatedAt = OffsetDateTime.now();
    tenantMapper.updateById(tenant);

    log.info("Updated system settings for tenant [{}]: concurrencyLimit={}, visibilityThreshold={}, sensitivity={}, retentionDays={}",
        tenantId, request.concurrencyLimit(), request.visibilityThreshold(),
        request.competitorSensitivity(), request.dataRetentionDays());

    return get();
  }

  // ====================== param 解析工具 ======================

  private int parseIntParam(String remark, String key, int defaultValue) {
    String[] pairs = remark.split(";");
    for (String pair : pairs) {
      String[] kv = pair.trim().split("=", 2);
      if (kv.length == 2 && key.equals(kv[0].trim())) {
        try {
          return Integer.parseInt(kv[1].trim());
        } catch (NumberFormatException e) {
          return defaultValue;
        }
      }
    }
    return defaultValue;
  }

  private String parseStringParam(String remark, String key, String defaultValue) {
    String[] pairs = remark.split(";");
    for (String pair : pairs) {
      String[] kv = pair.trim().split("=", 2);
      if (kv.length == 2 && key.equals(kv[0].trim())) {
        return kv[1].trim();
      }
    }
    return defaultValue;
  }

  private String setParam(String remark, String key, Object value) {
    if (value == null) return remark;
    String valStr = String.valueOf(value);
    if (remark.contains(key + "=")) {
      return remark.replaceAll(key + "=[^;]*", key + "=" + valStr);
    }
    String prefix = remark.endsWith(";") || remark.isEmpty() ? "" : ";";
    return remark + prefix + key + "=" + valStr;
  }
}
