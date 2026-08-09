package com.lingque.geo.sso.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.OffsetDateTime;

@TableName("sso_config")
public class SsoConfigEntity {

  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public Long tenantId;

  public String providerName;

  public String providerType;

  public String clientId;

  public String clientSecret;

  public String authorizationUri;

  public String tokenUri;

  public String userinfoUri;

  public String scopes;

  public Integer enabled;

  public Integer autoCreateUser;

  @TableLogic
  public Integer deleted;

  @TableField(fill = FieldFill.INSERT)
  public OffsetDateTime createdAt;

  @TableField(fill = FieldFill.INSERT_UPDATE)
  public OffsetDateTime updatedAt;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }
  public Long getTenantId() { return tenantId; }
  public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
  public String getProviderName() { return providerName; }
  public void setProviderName(String providerName) { this.providerName = providerName; }
  public String getProviderType() { return providerType; }
  public void setProviderType(String providerType) { this.providerType = providerType; }
  public String getClientId() { return clientId; }
  public void setClientId(String clientId) { this.clientId = clientId; }
  public String getClientSecret() { return clientSecret; }
  public void setClientSecret(String clientSecret) { this.clientSecret = clientSecret; }
  public String getAuthorizationUri() { return authorizationUri; }
  public void setAuthorizationUri(String authorizationUri) { this.authorizationUri = authorizationUri; }
  public String getTokenUri() { return tokenUri; }
  public void setTokenUri(String tokenUri) { this.tokenUri = tokenUri; }
  public String getUserinfoUri() { return userinfoUri; }
  public void setUserinfoUri(String userinfoUri) { this.userinfoUri = userinfoUri; }
  public String getScopes() { return scopes; }
  public void setScopes(String scopes) { this.scopes = scopes; }
  public Integer getEnabled() { return enabled; }
  public void setEnabled(Integer enabled) { this.enabled = enabled; }
  public Integer getAutoCreateUser() { return autoCreateUser; }
  public void setAutoCreateUser(Integer autoCreateUser) { this.autoCreateUser = autoCreateUser; }
  public Integer getDeleted() { return deleted; }
  public void setDeleted(Integer deleted) { this.deleted = deleted; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
  public OffsetDateTime getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
