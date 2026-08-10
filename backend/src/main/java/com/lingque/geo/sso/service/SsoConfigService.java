package com.lingque.geo.sso.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.security.SecretEncryptionService;
import com.lingque.geo.sso.dto.SsoConfigRequest;
import com.lingque.geo.sso.dto.SsoConfigResponse;
import com.lingque.geo.sso.entity.SsoConfigEntity;
import com.lingque.geo.sso.mapper.SsoConfigMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class SsoConfigService extends ServiceImpl<SsoConfigMapper, SsoConfigEntity> {

  private final TenantGuard tenantGuard;
  private final SecretEncryptionService secretEncryptionService;

  public SsoConfigService(TenantGuard tenantGuard, SecretEncryptionService secretEncryptionService) {
    this.tenantGuard = tenantGuard;
    this.secretEncryptionService = secretEncryptionService;
  }

  public List<SsoConfigResponse> listConfigs() {
    Long tenantId = tenantGuard.requireTenantId();
    return list(new LambdaQueryWrapper<SsoConfigEntity>()
            .eq(SsoConfigEntity::getTenantId, tenantId)
            .orderByDesc(SsoConfigEntity::getCreatedAt))
        .stream()
        .map(SsoConfigResponse::from)
        .toList();
  }

  public SsoConfigResponse create(SsoConfigRequest request) {
    Long tenantId = tenantGuard.requireTenantId();
    tenantGuard.requireTenantAdmin();
    validate(request);

    SsoConfigEntity entity = new SsoConfigEntity();
    entity.tenantId = tenantId;
    apply(entity, request);
    entity.enabled = Boolean.TRUE.equals(request.enabled()) ? 1 : 0;
    entity.autoCreateUser = Boolean.TRUE.equals(request.autoCreateUser()) ? 1 : 0;
    entity.deleted = 0;
    save(entity);
    return SsoConfigResponse.from(entity);
  }

  public SsoConfigResponse update(Long id, SsoConfigRequest request) {
    Long tenantId = tenantGuard.requireTenantId();
    tenantGuard.requireTenantAdmin();
    SsoConfigEntity entity = requireOwned(id, tenantId);
    validate(request);

    apply(entity, request);
    entity.enabled = Boolean.TRUE.equals(request.enabled()) ? 1 : 0;
    entity.autoCreateUser = Boolean.TRUE.equals(request.autoCreateUser()) ? 1 : 0;
    updateById(entity);
    return SsoConfigResponse.from(entity);
  }

  public void delete(Long id) {
    Long tenantId = tenantGuard.requireTenantId();
    tenantGuard.requireTenantAdmin();
    SsoConfigEntity entity = requireOwned(id, tenantId);
    removeById(entity.id);
  }

  public SsoConfigEntity requireEnabledById(Long providerId) {
    if (providerId == null) {
      throw new BizException("SSO 提供方不能为空");
    }
    SsoConfigEntity entity = getOne(new LambdaQueryWrapper<SsoConfigEntity>()
        .eq(SsoConfigEntity::getId, providerId)
        .eq(SsoConfigEntity::getEnabled, 1)
        .last("LIMIT 1"));
    if (entity == null) {
      throw new BizException("未找到已启用的单点登录配置");
    }
    return entity;
  }

  public SsoConfigEntity requireById(Long id) {
    SsoConfigEntity entity = getById(id);
    if (entity == null || entity.enabled == null || entity.enabled != 1) {
      throw new BizException("单点登录配置不存在");
    }
    return entity;
  }

  private void validate(SsoConfigRequest request) {
    if (!StringUtils.hasText(request.providerName())) {
      throw new BizException("SSO 提供方名称不能为空");
    }
    if (!StringUtils.hasText(request.providerType())) {
      throw new BizException("SSO 提供方类型不能为空");
    }
    if (!StringUtils.hasText(request.clientId())) {
      throw new BizException("Client ID 不能为空");
    }
    if (!StringUtils.hasText(request.authorizationUri())) {
      throw new BizException("授权地址（Authorization URI）不能为空");
    }
    if (!StringUtils.hasText(request.tokenUri())) {
      throw new BizException("令牌地址（Token URI）不能为空");
    }
    if (!StringUtils.hasText(request.userinfoUri())) {
      throw new BizException("用户信息地址（UserInfo URI）不能为空");
    }
  }

  private void apply(SsoConfigEntity entity, SsoConfigRequest request) {
    entity.providerName = request.providerName().trim();
    entity.providerType = request.providerType().trim();
    entity.clientId = request.clientId().trim();
    // 为空表示保持不变；仅当传入新值时才覆盖（防止更新时意外清空密钥）
    if (StringUtils.hasText(request.clientSecret())) {
      entity.clientSecret = secretEncryptionService.encrypt(request.clientSecret().trim());
    }
    entity.authorizationUri = request.authorizationUri().trim();
    entity.tokenUri = request.tokenUri().trim();
    entity.userinfoUri = request.userinfoUri().trim();
    entity.scopes = StringUtils.hasText(request.scopes()) ? request.scopes().trim() : "openid profile email";
  }

  private SsoConfigEntity requireOwned(Long id, Long tenantId) {
    SsoConfigEntity entity = getOne(new LambdaQueryWrapper<SsoConfigEntity>()
        .eq(SsoConfigEntity::getId, id)
        .eq(SsoConfigEntity::getTenantId, tenantId));
    if (entity == null) {
      throw new BizException("单点登录配置不存在或无权访问");
    }
    return entity;
  }
}
